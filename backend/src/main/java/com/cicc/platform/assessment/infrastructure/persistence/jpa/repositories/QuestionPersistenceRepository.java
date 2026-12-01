package com.cicc.platform.assessment.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.assessment.infrastructure.persistence.jpa.entities.QuestionPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionPersistenceRepository extends JpaRepository<QuestionPersistenceEntity, Long> {
    List<QuestionPersistenceEntity> findByAssessmentIdOrderByIdAsc(Long assessmentId);

    List<QuestionPersistenceEntity> findAllByOrderByIdAsc();

    @Query("select q.assessmentId, count(q) from QuestionPersistenceEntity q group by q.assessmentId")
    List<Object[]> countByAssessment();
}
