package com.cicc.platform.learning.application;

import com.cicc.platform.learning.application.commandservices.DocsImportCommandService;
import com.cicc.platform.learning.application.commandservices.DocsImportCommandService.ImportSummary;
import com.cicc.platform.learning.domain.model.commands.ImportDocsCommand;
import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;
import com.cicc.platform.learning.domain.model.valueobjects.Slug;
import com.cicc.platform.learning.domain.repositories.LearningPathRepository;
import com.cicc.platform.learning.domain.repositories.LessonRepository;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import com.cicc.platform.vault.application.VaultService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Import of the documentation as learning paths, with ficticious documents in a temporary folder.
 * Each test uses its own slugs, because the H2 database is shared by the tests.
 */
@SpringBootTest
@ActiveProfiles("test")
class DocsImportTest {
    @Autowired
    private DocsImportCommandService docsImportCommandService;

    @Autowired
    private LearningPathRepository learningPathRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private VaultService vaultService;

    @TempDir
    Path folder;

    private Path docs() throws IOException {
        var docs = folder.resolve("docs");
        Files.createDirectories(docs.resolve("02_Tema/img"));
        Files.write(docs.resolve("02_Tema/img/captura.png"), new byte[]{9, 8, 7, 6});
        Files.writeString(docs.resolve("README.md"), "# No se importa\n", StandardCharsets.UTF_8);
        Files.writeString(docs.resolve("bienvenida.md"), "# Bienvenida\n\nClave: Demo.2026x\n", StandardCharsets.UTF_8);
        Files.writeString(docs.resolve("02_Tema/paso10.md"), "# Paso diez\n\nFinal.\n", StandardCharsets.UTF_8);
        Files.writeString(docs.resolve("02_Tema/paso2.md"), "# Paso dos\n\n![Pantalla](img/captura.png)\n", StandardCharsets.UTF_8);
        Files.writeString(docs.resolve("02_Tema/guia.md"), "# Guía\n\nPrimero esta.\n", StandardCharsets.UTF_8);
        return docs;
    }

    private Path manifest(String prefix, String items) throws IOException {
        var manifest = folder.resolve("manifest.json");
        Files.writeString(manifest, """
                {
                  "source": "docs",
                  "exclude": ["README.md"],
                  "protect": ["valor-sin-etiqueta"],
                  "courses": [
                    {"slug": "%1$s-induccion", "position": 10, "area": "Transversal", "title": "01 · Inducción",
                     "description": "Primer paso.", "intro": "Empieza **aquí**.", "items": ["bienvenida.md", "README.md"]},
                    {"slug": "%1$s-tema", "position": 20, "area": "Mainframe", "title": "02 · Tema",
                     "description": "Segundo paso.", "items": %2$s}
                  ]
                }
                """.formatted(prefix, items), StandardCharsets.UTF_8);
        return manifest;
    }

    private ImportSummary success(Result<ImportSummary, ApplicationError> result) {
        assertThat(result).isInstanceOf(Result.Success.class);
        return ((Result.Success<ImportSummary, ApplicationError>) result).value();
    }

    private ApplicationError failure(Result<ImportSummary, ApplicationError> result) {
        assertThat(result).isInstanceOf(Result.Failure.class);
        return ((Result.Failure<ImportSummary, ApplicationError>) result).error();
    }

    @Test
    void importsCoursesInOrderWithProtectedPasswordsAndImages() throws IOException {
        docs();
        var manifest = manifest("prueba-a", "[\"02_Tema/guia.md\", \"02_Tema\"]");
        var summary = success(docsImportCommandService.handle(new ImportDocsCommand(manifest, null, false)));
        assertThat(summary.paths()).isEqualTo(2);
        assertThat(summary.lessons()).isEqualTo(4);
        assertThat(summary.secrets()).isEqualTo(1);
        assertThat(summary.assets()).isEqualTo(1);
        assertThat(summary.missingImages()).isEmpty();

        var induction = learningPathRepository.findBySlug(new Slug("prueba-a-induccion")).orElseThrow();
        assertThat(induction.getIntroHtml().html()).contains("<strong>aquí</strong>");
        var welcome = lessonRepository.findByLearningPathId(new LearningPathId(induction.getId()));
        assertThat(welcome).hasSize(1);
        assertThat(welcome.getFirst().getBodyHtml().html()).contains("⟦secreto:").doesNotContain("Demo.2026x");

        var topic = learningPathRepository.findBySlug(new Slug("prueba-a-tema")).orElseThrow();
        assertThat(topic.getArea()).isEqualTo("Mainframe");
        var lessons = lessonRepository.findByLearningPathId(new LearningPathId(topic.getId())).stream()
                .sorted(Comparator.comparingInt(lesson -> lesson.getPosition()))
                .toList();
        // A file named before its folder goes first and is not repeated; then natural order.
        assertThat(lessons).extracting(lesson -> lesson.getTitle()).containsExactly("Guía", "Paso dos", "Paso diez");
        var image = lessons.get(1).getBodyHtml().html();
        assertThat(image).containsPattern("<img src=\"/privado/[0-9a-f]{64}/\" alt=\"Pantalla\"");
        var key = image.replaceAll("(?s).*/privado/([0-9a-f]{64})/.*", "$1");
        var asset = vaultService.readAsset(key);
        assertThat(asset).isInstanceOf(Result.Success.class);
        var content = ((Result.Success<VaultService.AssetContent, ApplicationError>) asset).value();
        assertThat(content.contentType()).isEqualTo("image/png");
        assertThat(content.bytes()).containsExactly(9, 8, 7, 6);
    }

    @Test
    void runningAgainTouchesNothingAndUpdateRewritesInPlace() throws IOException {
        var docs = docs();
        var manifest = manifest("prueba-b", "[\"02_Tema\"]");
        success(docsImportCommandService.handle(new ImportDocsCommand(manifest, null, false)));
        var topic = learningPathRepository.findBySlug(new Slug("prueba-b-tema")).orElseThrow();
        var before = lessonRepository.findByLearningPathId(new LearningPathId(topic.getId()));

        var again = success(docsImportCommandService.handle(new ImportDocsCommand(manifest, null, false)));
        assertThat(again.paths()).isZero();
        assertThat(again.lessons()).isZero();
        assertThat(again.skipped()).isEqualTo(4);
        assertThat(again.secrets()).isZero();
        assertThat(again.assets()).isZero();

        Files.writeString(docs.resolve("02_Tema/guia.md"), "# Guía nueva\n\nCambió.\n", StandardCharsets.UTF_8);
        var updated = success(docsImportCommandService.handle(new ImportDocsCommand(manifest, null, true)));
        assertThat(updated.pathsUpdated()).isEqualTo(2);
        assertThat(updated.lessonsUpdated()).isEqualTo(4);
        var after = lessonRepository.findByLearningPathId(new LearningPathId(topic.getId()));
        assertThat(after).extracting(lesson -> lesson.getId())
                .containsExactlyInAnyOrderElementsOf(before.stream().map(lesson -> lesson.getId()).toList());
        assertThat(after).extracting(lesson -> lesson.getTitle()).contains("Guía nueva");
    }

    @Test
    void missingItemSavesNothing() throws IOException {
        docs();
        var manifest = manifest("prueba-c", "[\"no-existe\"]");
        var error = failure(docsImportCommandService.handle(new ImportDocsCommand(manifest, null, false)));
        assertThat(error.code()).isEqualTo("VALIDATION_ERROR");
        assertThat(error.details()).contains("no-existe: no existe");
        // The first course was imported before the error, and it was rolled back.
        assertThat(learningPathRepository.findBySlug(new Slug("prueba-c-induccion"))).isEmpty();
    }

    @Test
    void itemsOutsideTheSourceAndReservedSlugsAreRejected() throws IOException {
        docs();
        var outside = failure(docsImportCommandService.handle(
                new ImportDocsCommand(manifest("prueba-d", "[\"../manifest.json\"]"), null, false)));
        assertThat(outside.details()).contains("queda fuera de la carpeta de documentos");

        var reserved = folder.resolve("reservado.json");
        Files.writeString(reserved, """
                {"source": "docs", "courses": [{"slug": "fundamentos-qa", "title": "Copia", "items": []}]}
                """, StandardCharsets.UTF_8);
        var official = failure(docsImportCommandService.handle(new ImportDocsCommand(reserved, null, false)));
        assertThat(official.details()).contains("Slugs reservados para cursos oficiales: fundamentos-qa");
    }

    @Test
    void invalidManifestIsRejected() throws IOException {
        var broken = folder.resolve("roto.json");
        Files.writeString(broken, "{\"courses\": [{\"slug\": \"x\", \"title\": \"X\", \"area\": \"Otra\"}]}", StandardCharsets.UTF_8);
        var error = failure(docsImportCommandService.handle(new ImportDocsCommand(broken, null, false)));
        assertThat(error.details()).contains("el área debe ser Mainframe, Distribuido o Transversal");
    }

    @Test
    void theTopicOfTheManifestIsAppliedAlsoToPathsThatExist() throws IOException {
        docs();
        var manifest = manifest("prueba-e", "[\"02_Tema\"]");
        success(docsImportCommandService.handle(new ImportDocsCommand(manifest, null, false)));
        assertThat(learningPathRepository.findBySlug(new Slug("prueba-e-tema")).orElseThrow().getTopic()).isNull();

        Files.writeString(manifest, Files.readString(manifest).replace("\"title\": \"02 · Tema\",", "\"title\": \"02 · Tema\", \"topic\": \"mainframe\","));
        var again = success(docsImportCommandService.handle(new ImportDocsCommand(manifest, null, false)));
        assertThat(again.topics()).isEqualTo(1);
        assertThat(again.lessons()).isZero();
        assertThat(learningPathRepository.findBySlug(new Slug("prueba-e-tema")).orElseThrow().getTopic()).isEqualTo("mainframe");

        Files.writeString(manifest, Files.readString(manifest).replace("\"topic\": \"mainframe\"", "\"topic\": \"videos\""));
        var error = failure(docsImportCommandService.handle(new ImportDocsCommand(manifest, null, false)));
        assertThat(error.details()).contains("el tema «videos» no es una sección de la biblioteca");
    }
}
