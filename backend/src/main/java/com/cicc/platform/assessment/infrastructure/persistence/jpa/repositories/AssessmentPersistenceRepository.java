package com.cicc.platform.assessment.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.assessment.infrastructure.persistence.jpa.entities.AssessmentPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssessmentPersistenceRepository extends JpaRepository<AssessmentPersistenceEntity, Long> {
    List<AssessmentPersistenceEntity> findAllByOrderByIdAsc();
}
