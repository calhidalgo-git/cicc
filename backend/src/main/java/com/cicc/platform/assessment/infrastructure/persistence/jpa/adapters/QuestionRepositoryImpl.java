package com.cicc.platform.assessment.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.assessment.domain.model.aggregates.Question;
import com.cicc.platform.assessment.domain.repositories.QuestionRepository;
import com.cicc.platform.assessment.infrastructure.persistence.jpa.assemblers.AssessmentPersistenceAssembler;
import com.cicc.platform.assessment.infrastructure.persistence.jpa.repositories.QuestionPersistenceRepository;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class QuestionRepositoryImpl implements QuestionRepository {
    private final QuestionPersistenceRepository repository;

    public QuestionRepositoryImpl(QuestionPersistenceRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Question> findById(Long id) {
        return repository.findById(id).map(AssessmentPersistenceAssembler::toDomain);
    }

    @Override
    public List<Question> findByAssessmentId(Long assessmentId) {
        return repository.findByAssessmentIdOrderByIdAsc(assessmentId).stream().map(AssessmentPersistenceAssembler::toDomain).toList();
    }

    @Override
    public List<Question> findAll() {
        return repository.findAllByOrderByIdAsc().stream().map(AssessmentPersistenceAssembler::toDomain).toList();
    }

    @Override
    public Map<Long, Long> countByAssessment() {
        var counts = new HashMap<Long, Long>();
        for (Object[] row : repository.countByAssessment()) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return counts;
    }

    @Override
    public Question save(Question question) {
        return AssessmentPersistenceAssembler.toDomain(repository.save(AssessmentPersistenceAssembler.toPersistence(question)));
    }
}
