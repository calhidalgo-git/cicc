package com.cicc.platform.learning.interfaces.rest.transform;

import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.interfaces.rest.resources.LearningPathDetailResource;
import com.cicc.platform.learning.interfaces.rest.resources.LearningPathResource;
import com.cicc.platform.learning.interfaces.rest.resources.LessonSummaryResource;

import java.util.List;
import java.util.Set;

public class LearningPathResourceFromEntityAssembler {
    public static LearningPathResource toResourceFromEntity(LearningPath path, List<Lesson> lessons, Set<Long> completed) {
        var done = countCompleted(lessons, completed);
        return new LearningPathResource(path.getId(), path.getSlug().value(), path.getTitle(), path.getArea(),
                path.getDescription(), path.getPosition(), path.isOfficial(), path.getTopic(), lessons.size(), done, percent(done, lessons.size()));
    }

    public static LearningPathDetailResource toDetailResourceFromEntity(LearningPath path, List<Lesson> lessons, Set<Long> completed) {
        var done = countCompleted(lessons, completed);
        var summaries = lessons.stream()
                .map(lesson -> new LessonSummaryResource(lesson.getId(), lesson.getPosition(), lesson.getTitle(),
                        completed.contains(lesson.getId())))
                .toList();
        return new LearningPathDetailResource(path.getId(), path.getSlug().value(), path.getTitle(), path.getArea(),
                path.getDescription(), path.getIntroHtml().html(), path.isOfficial(), path.getTopic(), summaries, done,
                percent(done, lessons.size()));
    }

    private static int countCompleted(List<Lesson> lessons, Set<Long> completed) {
        return (int) lessons.stream().filter(lesson -> completed.contains(lesson.getId())).count();
    }

    private static int percent(int done, int total) {
        return total == 0 ? 0 : (int) Math.round(100.0 * done / total);
    }
}
