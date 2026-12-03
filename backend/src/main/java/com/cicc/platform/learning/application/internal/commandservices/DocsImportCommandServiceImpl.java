package com.cicc.platform.learning.application.internal.commandservices;

import com.cicc.platform.learning.application.internal.outboundservices.acl.ExternalContentService;
import com.cicc.platform.learning.application.commandservices.DocsImportCommandService;
import com.cicc.platform.learning.application.internal.outboundservices.acl.ExternalVaultService;
import com.cicc.platform.learning.application.internal.outboundservices.catalog.OfficialCourseCatalog;
import com.cicc.platform.learning.application.internal.outboundservices.docs.DocsManifestReader;
import com.cicc.platform.learning.application.internal.outboundservices.docs.DocumentConverter;
import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.domain.model.commands.CreateLearningPathCommand;
import com.cicc.platform.learning.domain.model.commands.ImportDocsCommand;
import com.cicc.platform.learning.domain.model.commands.UpdateLearningPathCommand;
import com.cicc.platform.learning.domain.model.valueobjects.DocsManifest;
import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;
import com.cicc.platform.learning.domain.model.valueobjects.Slug;
import com.cicc.platform.learning.domain.repositories.LearningPathRepository;
import com.cicc.platform.learning.domain.repositories.LessonRepository;
import com.cicc.platform.learning.infrastructure.docs.CommonMarkDocumentConverter;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Port of {@code import_docs} (Django): the documentation of the area becomes learning paths.
 * <ul>
 *     <li>Without {@code update} nothing that exists is touched, even if it was edited.</li>
 *     <li>With {@code update} paths and lessons are rewritten in place, so the progress is kept.</li>
 *     <li>Repeated passwords and images are not duplicated.</li>
 *     <li>All or nothing: on any error nothing is saved in the database.</li>
 * </ul>
 */
@Service
@Slf4j
public class DocsImportCommandServiceImpl implements DocsImportCommandService {
    private static final int MAX_TITLE = 200;

    private final DocsManifestReader manifestReader;
    private final DocumentConverter documentConverter;
    private final ExternalVaultService externalVaultService;
    private final OfficialCourseCatalog officialCourseCatalog;
    private final LearningPathRepository learningPathRepository;
    private final LessonRepository lessonRepository;
    private final ExternalContentService externalContentService;
    private final TransactionTemplate transactionTemplate;

    public DocsImportCommandServiceImpl(DocsManifestReader manifestReader,
                                        DocumentConverter documentConverter,
                                        ExternalVaultService externalVaultService,
                                        OfficialCourseCatalog officialCourseCatalog,
                                        LearningPathRepository learningPathRepository,
                                        LessonRepository lessonRepository,
                                        ExternalContentService externalContentService,
                                        PlatformTransactionManager transactionManager) {
        this.manifestReader = manifestReader;
        this.documentConverter = documentConverter;
        this.externalVaultService = externalVaultService;
        this.officialCourseCatalog = officialCourseCatalog;
        this.learningPathRepository = learningPathRepository;
        this.lessonRepository = lessonRepository;
        this.externalContentService = externalContentService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public Result<ImportSummary, ApplicationError> handle(ImportDocsCommand command) {
        try {
            var manifestPath = command.manifestPath().toAbsolutePath().normalize();
            var manifest = manifestReader.read(manifestPath);
            var source = resolveSource(command, manifest, manifestPath);
            var reserved = officialCourseCatalog.courses().stream()
                    .map(course -> course.slug())
                    .filter(slug -> manifest.courses().stream().anyMatch(course -> course.slug().equals(slug)))
                    .collect(Collectors.toCollection(TreeSet::new));
            if (!reserved.isEmpty()) {
                throw new IllegalArgumentException("Slugs reservados para cursos oficiales: " + String.join(", ", reserved));
            }
            var topics = externalContentService.knowledgeTopics();
            for (var course : manifest.courses()) {
                if (course.topic() != null && !topics.contains(course.topic())) {
                    throw new IllegalArgumentException("%s: el tema «%s» no es una sección de la biblioteca.".formatted(course.slug(), course.topic()));
                }
            }
            var run = new Run(source, manifest, command.update());
            transactionTemplate.executeWithoutResult(status -> manifest.courses().forEach(run::importCourse));
            return Result.success(run.summary());
        } catch (IllegalArgumentException | UncheckedIOException e) {
            return Result.failure(ApplicationError.validationError("import-docs", e.getMessage()));
        } catch (RuntimeException e) {
            log.error("Could not import the documentation: {}", e.getMessage());
            return Result.failure(ApplicationError.unexpected("import-docs", e.getMessage()));
        }
    }

    private static Path resolveSource(ImportDocsCommand command, DocsManifest manifest, Path manifestPath) {
        Path source = command.source();
        if (source == null) {
            if (manifest.source() == null || manifest.source().isBlank()) {
                throw new IllegalArgumentException("Indica la carpeta de documentos con --cicc.import.source o «source».");
            }
            source = Path.of(manifest.source());
            if (!source.isAbsolute()) {
                // A relative source is read from the folder of the manifest.
                source = manifestPath.getParent().resolve(source);
            }
        }
        source = source.toAbsolutePath().normalize();
        if (!Files.isDirectory(source)) {
            throw new IllegalArgumentException("No existe la carpeta de documentos: " + source);
        }
        return source;
    }

    /**
     * One import: the counters and the protected content stored on the way.
     */
    private final class Run implements DocumentConverter.ContentProtector {
        private final Path source;
        private final DocsManifest manifest;
        private final boolean update;
        private final Set<String> exclude;
        private final List<String> always;
        private final List<String> missingImages = new ArrayList<>();
        private int paths;
        private int pathsUpdated;
        private int lessons;
        private int lessonsUpdated;
        private int skipped;
        private int topics;
        private int secrets;
        private int assets;

        private Run(Path source, DocsManifest manifest, boolean update) {
            this.source = source;
            this.manifest = manifest;
            this.update = update;
            this.exclude = Set.copyOf(manifest.exclude());
            this.always = manifest.protect().stream()
                    .distinct()
                    .sorted(Comparator.comparingInt(String::length).reversed())
                    .toList();
        }

        private ImportSummary summary() {
            return new ImportSummary(paths, pathsUpdated, lessons, lessonsUpdated, skipped, secrets, assets,
                    List.copyOf(missingImages), topics);
        }

        @Override
        public String protectSecret(String value, String context) {
            var stored = externalVaultService.protectSecret(value, context);
            if (stored.created()) {
                secrets++;
            }
            return stored.reference();
        }

        @Override
        public String storeImage(byte[] content, String fileName) {
            var stored = externalVaultService.storeImage(content, CommonMarkDocumentConverter.contentTypeOf(fileName));
            if (stored.created()) {
                assets++;
            }
            return stored.reference();
        }

        @Override
        public List<String> alwaysProtected() {
            return always;
        }

        private void importCourse(DocsManifest.Course course) {
            var files = courseFiles(course);
            var slug = new Slug(course.slug());
            var introHtml = documentConverter.render(course.intro());
            var path = learningPathRepository.findBySlug(slug).orElse(null);
            if (path == null) {
                path = learningPathRepository.save(new LearningPath(new CreateLearningPathCommand(
                        course.title(), course.slug(), course.area(), course.description(), introHtml, course.position()), slug));
                paths++;
            } else if (update) {
                path = learningPathRepository.save(path.update(new UpdateLearningPathCommand(
                        path.getId(), course.title(), course.slug(), course.area(), course.description(), introHtml,
                        course.position()), slug));
                pathsUpdated++;
            }
            // The topic of the manifest is always applied, also without update: it does not touch the content.
            if (course.topic() != null && !course.topic().equals(path.getTopic())) {
                path = learningPathRepository.save(path.assignTopic(course.topic()));
                topics++;
            }
            var pathId = new LearningPathId(path.getId());
            var existing = new HashMap<Integer, Lesson>();
            lessonRepository.findByLearningPathId(pathId).forEach(lesson -> existing.put(lesson.getPosition(), lesson));
            int position = 0;
            for (var file : files) {
                position++;
                var lesson = existing.get(position);
                if (lesson != null && !update) {
                    skipped++;
                    continue;
                }
                var fileName = file.getFileName().toString();
                var stem = fileName.contains(".") ? fileName.substring(0, fileName.lastIndexOf('.')) : fileName;
                var converted = documentConverter.convert(file, source, "%s · %s".formatted(course.title(), stem), this);
                missingImages.addAll(converted.missingImages());
                var title = truncate(converted.title());
                if (lesson == null) {
                    lessonRepository.save(new Lesson(pathId, title, converted.html(), "", position));
                    lessons++;
                } else {
                    lessonRepository.save(lesson.update(title, converted.html(), "", lesson.getPosition()));
                    lessonsUpdated++;
                }
            }
        }

        /**
         * The documents of a course, in order. A folder gives its {@code .md} files in natural
         * order (not its subfolders). A file named before its folder goes first and is not repeated.
         */
        private List<Path> courseFiles(DocsManifest.Course course) {
            var files = new LinkedHashSet<Path>();
            for (var item : course.items()) {
                var target = source.resolve(item).toAbsolutePath().normalize();
                if (!target.startsWith(source)) {
                    throw new IllegalArgumentException("%s: queda fuera de la carpeta de documentos.".formatted(item));
                }
                if (Files.isDirectory(target)) {
                    try (var listing = Files.list(target)) {
                        listing.filter(Files::isRegularFile)
                                .filter(file -> file.getFileName().toString().toLowerCase().endsWith(".md"))
                                .sorted(CommonMarkDocumentConverter.NATURAL_ORDER)
                                .forEach(files::add);
                    } catch (IOException e) {
                        throw new UncheckedIOException("No se pudo leer la carpeta " + item, e);
                    }
                } else if (Files.isRegularFile(target)) {
                    files.add(target);
                } else {
                    throw new IllegalArgumentException("%s: no existe en %s".formatted(item, source));
                }
            }
            return files.stream()
                    .filter(file -> !exclude.contains(source.relativize(file).toString().replace('\\', '/')))
                    .toList();
        }
    }

    private static String truncate(String title) {
        return title.length() > MAX_TITLE ? title.substring(0, MAX_TITLE) : title;
    }
}
