package com.cicc.platform.learning.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.learning.infrastructure.persistence.jpa.entities.LessonPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LessonPersistenceRepository extends JpaRepository<LessonPersistenceEntity, Long> {
    List<LessonPersistenceEntity> findByLearningPathIdOrderByPositionAsc(Long learningPathId);

    boolean existsByLearningPathIdAndPosition(Long learningPathId, int position);

    boolean existsByLearningPathIdAndPositionAndIdIsNot(Long learningPathId, int position, Long id);
}
