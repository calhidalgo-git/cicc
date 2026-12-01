package com.cicc.platform.learning.application.queryservices;

import com.cicc.platform.learning.domain.model.queries.GetCompletedLessonIdsByUserIdQuery;

import java.util.Set;

public interface ProgressQueryService {
    Set<Long> handle(GetCompletedLessonIdsByUserIdQuery query);
}
