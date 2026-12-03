package com.cicc.platform.learning.application.internal.commandservices;

import com.cicc.platform.learning.domain.model.commands.AssignLearningPathTopicCommand;
import com.cicc.platform.learning.application.internal.outboundservices.acl.ExternalContentService;
import com.cicc.platform.learning.application.commandservices.LearningPathCommandService;
import com.cicc.platform.learning.application.internal.outboundservices.catalog.OfficialCourseCatalog;
import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.domain.model.commands.CreateLearningPathCommand;
import com.cicc.platform.learning.domain.model.commands.SeedOfficialCoursesCommand;
import com.cicc.platform.learning.domain.model.commands.UpdateLearningPathCommand;
import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;
import com.cicc.platform.learning.domain.model.valueobjects.Slug;
import com.cicc.platform.learning.domain.repositories.LearningPathRepository;
import com.cicc.platform.learning.domain.repositories.LessonRepository;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Learning path command service implementation.
 * <p>
 *     The slugs of the official courses are reserved: a local path never gets one, and an
 *     official course never changes its own (decision D4).
 * </p>
 */
@Service
@Slf4j
public class LearningPathCommandServiceImpl implements LearningPathCommandService {
    private final LearningPathRepository learningPathRepository;
    private final LessonRepository lessonRepository;
    private final OfficialCourseCatalog officialCourseCatalog;
    private final ExternalContentService externalContentService;

    public LearningPathCommandServiceImpl(LearningPathRepository learningPathRepository,
                                          LessonRepository lessonRepository,
                                          OfficialCourseCatalog officialCourseCatalog,
                                          ExternalContentService externalContentService) {
        this.learningPathRepository = learningPathRepository;
        this.lessonRepository = lessonRepository;
        this.officialCourseCatalog = officialCourseCatalog;
        this.externalContentService = externalContentService;
    }

    @Override
    public Result<LearningPath, ApplicationError> handle(CreateLearningPathCommand command) {
        var reserved = officialSlugs();
        Slug slug;
        if (command.slug() == null || command.slug().isBlank()) {
            slug = uniqueSlug(Slug.fromTitle(command.title()), reserved);
        } else {
            slug = new Slug(command.slug());
            if (reserved.contains(slug.value())) {
                return Result.failure(ApplicationError.businessRuleViolation(
                        "official-slug", "The slug '%s' is reserved for an official course".formatted(slug.value())));
            }
            if (learningPathRepository.existsBySlug(slug)) {
                return Result.failure(ApplicationError.conflict("LearningPath", "Slug '%s' already exists".formatted(slug.value())));
            }
        }
        try {
            return Result.success(learningPathRepository.save(new LearningPath(command, slug)));
        } catch (RuntimeException e) {
            log.error("Could not create learning path {}: {}", command.title(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("create-learning-path", "The learning path could not be saved"));
        }
    }

    @Override
    public Result<LearningPath, ApplicationError> handle(UpdateLearningPathCommand command) {
        var existing = learningPathRepository.findById(command.learningPathId());
        if (existing.isEmpty()) {
            return Result.failure(ApplicationError.notFound("LearningPath", command.learningPathId().toString()));
        }
        var path = existing.get();
        var newSlug = command.slug() == null || command.slug().isBlank() ? path.getSlug() : new Slug(command.slug());
        if (path.wouldLeaveOfficialSlug(newSlug)) {
            return Result.failure(ApplicationError.businessRuleViolation(
                    "official-slug", "The slug of an official course cannot change"));
        }
        if (!path.isOfficial() && !newSlug.equals(path.getSlug()) && officialSlugs().contains(newSlug.value())) {
            return Result.failure(ApplicationError.businessRuleViolation(
                    "official-slug", "The slug '%s' is reserved for an official course".formatted(newSlug.value())));
        }
        if (learningPathRepository.existsBySlugAndIdIsNot(newSlug, path.getId())) {
            return Result.failure(ApplicationError.conflict("LearningPath", "Slug '%s' already exists".formatted(newSlug.value())));
        }
        try {
            return Result.success(learningPathRepository.save(path.update(command, newSlug)));
        } catch (RuntimeException e) {
            log.error("Could not update learning path {}: {}", command.learningPathId(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("update-learning-path", "The learning path could not be saved"));
        }
    }

    @Override
    public Result<LearningPath, ApplicationError> handle(AssignLearningPathTopicCommand command) {
        var existing = learningPathRepository.findById(command.learningPathId());
        if (existing.isEmpty()) {
            return Result.failure(ApplicationError.notFound("LearningPath", command.learningPathId().toString()));
        }
        if (command.topic() != null && !externalContentService.knowledgeTopics().contains(command.topic())) {
            return Result.failure(ApplicationError.validationError(
                    "topic", "'%s' is not a topic of the library".formatted(command.topic())));
        }
        try {
            return Result.success(learningPathRepository.save(existing.get().assignTopic(command.topic())));
        } catch (RuntimeException e) {
            log.error("Could not assign the topic of path {}: {}", command.learningPathId(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("assign-topic", "The learning path could not be saved"));
        }
    }

    @Override
    @Transactional
    public SeedSummary handle(SeedOfficialCoursesCommand command) {
        int paths = 0;
        int lessons = 0;
        var occupied = new ArrayList<String>();
        for (var course : officialCourseCatalog.courses()) {
            var slug = new Slug(course.slug());
            var path = learningPathRepository.findBySlug(slug).orElse(null);
            if (path == null) {
                path = learningPathRepository.save(LearningPath.official(
                        slug, course.title(), course.area(), course.description(), course.introHtml(), course.position())
                        .assignTopic(course.topic()));
                paths++;
            }
            var pathId = new LearningPathId(path.getId());
            var existing = lessonRepository.findByLearningPathId(pathId);
            var byKey = existing.stream()
                    .filter(Lesson::isOfficial)
                    .collect(Collectors.toMap(Lesson::getOfficialKey, lesson -> lesson, (a, b) -> a));
            var byPosition = new HashMap<Integer, Lesson>();
            existing.forEach(lesson -> byPosition.put(lesson.getPosition(), lesson));
            for (var item : course.lessons()) {
                var key = course.slug() + ":" + item.position();
                if (byKey.containsKey(key)) {
                    continue;
                }
                if (byPosition.containsKey(item.position())) {
                    // A lesson of your own uses that position: the official one is not created.
                    occupied.add("%s, %d: %s".formatted(course.title(), item.position(), item.title()));
                    continue;
                }
                var lesson = lessonRepository.save(Lesson.official(pathId, item.title(), item.bodyHtml(), item.position(), key));
                byPosition.put(item.position(), lesson);
                lessons++;
            }
        }
        return new SeedSummary(paths, lessons, occupied);
    }

    private Set<String> officialSlugs() {
        return officialCourseCatalog.courses().stream().map(course -> course.slug()).collect(Collectors.toSet());
    }

    private Slug uniqueSlug(Slug base, Set<String> reserved) {
        var candidate = base;
        var number = 2;
        while (reserved.contains(candidate.value()) || learningPathRepository.existsBySlug(candidate)) {
            candidate = base.withSuffix(number);
            number++;
        }
        return candidate;
    }
}
