package com.cicc.platform.learning.application.queryservices;

import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.queries.GetAllLearningPathsQuery;
import com.cicc.platform.learning.domain.model.queries.GetLearningPathByIdQuery;
import com.cicc.platform.learning.domain.model.queries.GetLearningPathBySlugQuery;

import java.util.List;
import java.util.Optional;

public interface LearningPathQueryService {
    List<LearningPath> handle(GetAllLearningPathsQuery query);

    Optional<LearningPath> handle(GetLearningPathBySlugQuery query);

    Optional<LearningPath> handle(GetLearningPathByIdQuery query);
}
