package com.cicc.platform.assessment.application.queryservices;

import com.cicc.platform.assessment.domain.model.aggregates.Attempt;
import com.cicc.platform.assessment.domain.model.queries.GetAllFinishedAttemptsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAttemptByIdQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAttemptsByUserIdQuery;

import java.util.List;
import java.util.Optional;

public interface AttemptQueryService {
    Optional<Attempt> handle(GetAttemptByIdQuery query);

    List<Attempt> handle(GetAttemptsByUserIdQuery query);

    List<Attempt> handle(GetAllFinishedAttemptsQuery query);
}
