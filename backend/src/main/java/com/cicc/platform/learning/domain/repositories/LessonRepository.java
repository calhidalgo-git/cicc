package com.cicc.platform.learning.domain.repositories;

import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;

import java.util.List;
import java.util.Optional;

/**
 * Lesson repository port.
 */
public interface LessonRepository {
    Optional<Lesson> findById(Long id);

    /**
     * Lessons of a path ordered by position.
     */
    List<Lesson> findByLearningPathId(LearningPathId learningPathId);

    List<Lesson> findAll();

    boolean existsByLearningPathIdAndPosition(LearningPathId learningPathId, int position);

    boolean existsByLearningPathIdAndPositionAndIdIsNot(LearningPathId learningPathId, int position, Long id);

    Lesson save(Lesson lesson);
}
