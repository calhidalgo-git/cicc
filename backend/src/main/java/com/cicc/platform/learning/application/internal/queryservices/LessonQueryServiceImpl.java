package com.cicc.platform.learning.application.internal.queryservices;

import com.cicc.platform.learning.application.queryservices.LessonQueryService;
import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.domain.model.queries.GetAllLessonsQuery;
import com.cicc.platform.learning.domain.model.queries.GetLessonByIdQuery;
import com.cicc.platform.learning.domain.model.queries.GetLessonsByLearningPathIdQuery;
import com.cicc.platform.learning.domain.repositories.LearningPathRepository;
import com.cicc.platform.learning.domain.repositories.LessonRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

@Service
public class LessonQueryServiceImpl implements LessonQueryService {
    private final LessonRepository lessonRepository;
    private final LearningPathRepository learningPathRepository;

    public LessonQueryServiceImpl(LessonRepository lessonRepository, LearningPathRepository learningPathRepository) {
        this.lessonRepository = lessonRepository;
        this.learningPathRepository = learningPathRepository;
    }

    @Override
    public List<Lesson> handle(GetLessonsByLearningPathIdQuery query) {
        return lessonRepository.findByLearningPathId(query.learningPathId());
    }

    @Override
    public Optional<Lesson> handle(GetLessonByIdQuery query) {
        return lessonRepository.findById(query.lessonId().value());
    }

    @Override
    public List<Lesson> handle(GetAllLessonsQuery query) {
        // Same order as the Django listing: path position, path id, lesson position.
        var order = new HashMap<Long, Integer>();
        var paths = learningPathRepository.findAll();
        for (int i = 0; i < paths.size(); i++) {
            order.put(paths.get(i).getId(), i);
        }
        return lessonRepository.findAll().stream()
                .sorted(Comparator
                        .comparing((Lesson lesson) -> order.getOrDefault(lesson.getLearningPathId().value(), Integer.MAX_VALUE))
                        .thenComparingInt(Lesson::getPosition))
                .toList();
    }
}
