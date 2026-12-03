package com.cicc.platform.learning.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.learning.infrastructure.persistence.jpa.entities.LearningPathPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LearningPathPersistenceRepository extends JpaRepository<LearningPathPersistenceEntity, Long> {
    Optional<LearningPathPersistenceEntity> findBySlug(String slug);

    List<LearningPathPersistenceEntity> findAllByOrderByPositionAscIdAsc();

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdIsNot(String slug, Long id);
}
