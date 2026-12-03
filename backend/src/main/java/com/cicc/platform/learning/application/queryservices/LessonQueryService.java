package com.cicc.platform.learning.application.queryservices;

import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.domain.model.queries.GetAllLessonsQuery;
import com.cicc.platform.learning.domain.model.queries.GetLessonByIdQuery;
import com.cicc.platform.learning.domain.model.queries.GetLessonsByLearningPathIdQuery;

import java.util.List;
import java.util.Optional;

public interface LessonQueryService {
    List<Lesson> handle(GetLessonsByLearningPathIdQuery query);

    Optional<Lesson> handle(GetLessonByIdQuery query);

    List<Lesson> handle(GetAllLessonsQuery query);
}
