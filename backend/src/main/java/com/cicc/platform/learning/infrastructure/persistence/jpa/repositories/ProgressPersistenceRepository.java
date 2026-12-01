package com.cicc.platform.learning.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.learning.infrastructure.persistence.jpa.entities.ProgressPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProgressPersistenceRepository extends JpaRepository<ProgressPersistenceEntity, Long> {
    boolean existsByUserIdAndLessonId(Long userId, Long lessonId);

    @Query("select p.lessonId from ProgressPersistenceEntity p where p.userId = :userId")
    List<Long> findLessonIdsByUserId(@Param("userId") Long userId);
}
