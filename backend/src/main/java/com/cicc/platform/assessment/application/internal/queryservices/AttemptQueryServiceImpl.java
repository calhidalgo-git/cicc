package com.cicc.platform.assessment.application.internal.queryservices;

import com.cicc.platform.assessment.application.queryservices.AttemptQueryService;
import com.cicc.platform.assessment.domain.model.aggregates.Attempt;
import com.cicc.platform.assessment.domain.model.queries.GetAllFinishedAttemptsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAttemptByIdQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAttemptsByUserIdQuery;
import com.cicc.platform.assessment.domain.repositories.AttemptRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AttemptQueryServiceImpl implements AttemptQueryService {
    private final AttemptRepository attemptRepository;

    public AttemptQueryServiceImpl(AttemptRepository attemptRepository) {
        this.attemptRepository = attemptRepository;
    }

    @Override
    public Optional<Attempt> handle(GetAttemptByIdQuery query) {
        return attemptRepository.findById(query.attemptId());
    }

    @Override
    public List<Attempt> handle(GetAttemptsByUserIdQuery query) {
        return attemptRepository.findByUserId(query.userId());
    }

    @Override
    public List<Attempt> handle(GetAllFinishedAttemptsQuery query) {
        return attemptRepository.findAllFinished();
    }
}
