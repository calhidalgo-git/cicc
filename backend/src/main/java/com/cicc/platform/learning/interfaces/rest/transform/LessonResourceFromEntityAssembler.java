package com.cicc.platform.learning.interfaces.rest.transform;

import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.interfaces.rest.resources.LessonDetailResource;
import com.cicc.platform.learning.interfaces.rest.resources.LessonListItemResource;
import com.cicc.platform.learning.interfaces.rest.resources.LessonResource;

import java.util.List;
import java.util.Set;

public class LessonResourceFromEntityAssembler {
    public static LessonResource toResourceFromEntity(Lesson lesson) {
        return new LessonResource(lesson.getId(), lesson.getLearningPathId().value(), lesson.getTitle(),
                lesson.getBodyHtml().html(), lesson.getBody(), lesson.getPosition(), lesson.isOfficial());
    }

    /**
     * The lesson at {@code index} of the ordered lessons of its path.
     */
    public static LessonDetailResource toDetailResourceFromEntity(LearningPath path, List<Lesson> lessons, int index, Set<Long> completed) {
        var lesson = lessons.get(index);
        Integer previous = index > 0 ? lessons.get(index - 1).getPosition() : null;
        Integer next = index + 1 < lessons.size() ? lessons.get(index + 1).getPosition() : null;
        return new LessonDetailResource(lesson.getId(), path.getSlug().value(), path.getTitle(), lesson.getPosition(),
                index + 1, lessons.size(), lesson.getTitle(), lesson.getBodyHtml().html(), lesson.getBody(),
                completed.contains(lesson.getId()), previous, next);
    }

    public static LessonListItemResource toListItemResourceFromEntity(Lesson lesson, LearningPath path, Set<Long> completed) {
        return new LessonListItemResource(lesson.getId(), path.getSlug().value(), path.getTitle(), lesson.getPosition(),
                lesson.getTitle(), completed.contains(lesson.getId()));
    }
}
