package com.cicc.platform.learning.interfaces.acl;

import com.cicc.platform.learning.application.queryservices.LearningPathQueryService;
import com.cicc.platform.learning.application.queryservices.LessonQueryService;
import com.cicc.platform.learning.application.queryservices.ProgressQueryService;
import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.queries.GetAllLearningPathsQuery;
import com.cicc.platform.learning.domain.model.queries.GetAllLessonsQuery;
import com.cicc.platform.learning.domain.model.queries.GetCompletedLessonIdsByUserIdQuery;
import com.cicc.platform.learning.domain.model.queries.GetLearningPathByIdQuery;
import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;
import com.cicc.platform.learning.domain.model.valueobjects.UserId;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Learning context facade for the other contexts.
 */
@Service
public class LearningContextFacade {
    private final LearningPathQueryService learningPathQueryService;
    private final LessonQueryService lessonQueryService;
    private final ProgressQueryService progressQueryService;

    public LearningContextFacade(LearningPathQueryService learningPathQueryService, LessonQueryService lessonQueryService,
                                 ProgressQueryService progressQueryService) {
        this.learningPathQueryService = learningPathQueryService;
        this.lessonQueryService = lessonQueryService;
        this.progressQueryService = progressQueryService;
    }

    /**
     * Slug and title of a learning path.
     *
     * @param learningPathId the id
     * @return the summary, or empty when the path does not exist
     */
    public Optional<LearningPathSummary> fetchLearningPathSummary(Long learningPathId) {
        if (learningPathId == null || learningPathId <= 0) {
            return Optional.empty();
        }
        return learningPathQueryService.handle(new GetLearningPathByIdQuery(new LearningPathId(learningPathId)))
                .map(path -> new LearningPathSummary(path.getId(), path.getSlug().value(), path.getTitle()));
    }

    /**
     * Every path in catalog order with its number of lessons.
     */
    public List<PathWithLessons> pathsWithLessonCounts() {
        var counts = lessonQueryService.handle(new GetAllLessonsQuery()).stream()
                .collect(Collectors.groupingBy(lesson -> lesson.getLearningPathId().value(), Collectors.counting()));
        return learningPathQueryService.handle(new GetAllLearningPathsQuery()).stream()
                .map(path -> new PathWithLessons(path.getId(), path.getSlug().value(), path.getTitle(), path.getArea(),
                        path.getDescription(), counts.getOrDefault(path.getId(), 0L)))
                .toList();
    }

    /**
     * Paths whose title or description contains the text, ignoring case.
     */
    public List<LearningPathSummary> searchPaths(String text) {
        var needle = text.toLowerCase(Locale.ROOT);
        return learningPathQueryService.handle(new GetAllLearningPathsQuery()).stream()
                .filter(path -> path.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                        || path.getDescription().toLowerCase(Locale.ROOT).contains(needle))
                .map(path -> new LearningPathSummary(path.getId(), path.getSlug().value(), path.getTitle()))
                .toList();
    }

    /**
     * Lessons whose title, plain text or path title contains the text, ignoring case.
     */
    public List<LessonMatch> searchLessons(String text) {
        var needle = text.toLowerCase(Locale.ROOT);
        Map<Long, LearningPath> paths = learningPathQueryService.handle(new GetAllLearningPathsQuery()).stream()
                .collect(Collectors.toMap(LearningPath::getId, Function.identity()));
        return lessonQueryService.handle(new GetAllLessonsQuery()).stream()
                .filter(lesson -> paths.containsKey(lesson.getLearningPathId().value()))
                .filter(lesson -> {
                    var path = paths.get(lesson.getLearningPathId().value());
                    return lesson.getTitle().toLowerCase(Locale.ROOT).contains(needle)
                            || lesson.getBody().toLowerCase(Locale.ROOT).contains(needle)
                            || path.getTitle().toLowerCase(Locale.ROOT).contains(needle);
                })
                .map(lesson -> {
                    var path = paths.get(lesson.getLearningPathId().value());
                    return new LessonMatch(lesson.getId(), lesson.getTitle(), lesson.getPosition(), path.getSlug().value(), path.getTitle());
                })
                .toList();
    }

    /**
     * How many lessons the user completed.
     */
    public long countCompletedLessons(Long userId) {
        if (userId == null || userId <= 0) {
            return 0;
        }
        return progressQueryService.handle(new GetCompletedLessonIdsByUserIdQuery(new UserId(userId))).size();
    }

    /**
     * The paths placed in a topic of the library, in catalog order, with the progress of a person.
     *
     * @param userId the person, or null for no progress
     * @return the paths that have a topic
     */
    public List<TopicPath> pathsWithTopic(Long userId) {
        var completed = userId == null || userId <= 0
                ? java.util.Set.<Long>of()
                : progressQueryService.handle(new GetCompletedLessonIdsByUserIdQuery(new UserId(userId)));
        var lessonsByPath = lessonQueryService.handle(new GetAllLessonsQuery()).stream()
                .collect(Collectors.groupingBy(lesson -> lesson.getLearningPathId().value()));
        return learningPathQueryService.handle(new GetAllLearningPathsQuery()).stream()
                .filter(path -> path.getTopic() != null)
                .map(path -> {
                    var lessons = lessonsByPath.getOrDefault(path.getId(), List.of());
                    var done = (int) lessons.stream().filter(lesson -> completed.contains(lesson.getId())).count();
                    return new TopicPath(path.getId(), path.getSlug().value(), path.getTitle(), path.getArea(), path.getTopic(),
                            lessons.size(), done);
                })
                .toList();
    }

    public record TopicPath(Long id, String slug, String title, String area, String topic, int lessonCount, int completedCount) {
    }

    public record LearningPathSummary(Long id, String slug, String title) {
    }

    public record PathWithLessons(Long id, String slug, String title, String area, String description, long lessonCount) {
    }

    public record LessonMatch(Long id, String title, int position, String learningPathSlug, String learningPathTitle) {
    }
}
