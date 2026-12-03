package com.cicc.platform.learning.application.internal.queryservices;

import com.cicc.platform.learning.application.queryservices.LearningPathQueryService;
import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.queries.GetAllLearningPathsQuery;
import com.cicc.platform.learning.domain.model.queries.GetLearningPathByIdQuery;
import com.cicc.platform.learning.domain.model.queries.GetLearningPathBySlugQuery;
import com.cicc.platform.learning.domain.repositories.LearningPathRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class LearningPathQueryServiceImpl implements LearningPathQueryService {
    private final LearningPathRepository learningPathRepository;

    public LearningPathQueryServiceImpl(LearningPathRepository learningPathRepository) {
        this.learningPathRepository = learningPathRepository;
    }

    @Override
    public List<LearningPath> handle(GetAllLearningPathsQuery query) {
        return learningPathRepository.findAll();
    }

    @Override
    public Optional<LearningPath> handle(GetLearningPathBySlugQuery query) {
        return learningPathRepository.findBySlug(query.slug());
    }

    @Override
    public Optional<LearningPath> handle(GetLearningPathByIdQuery query) {
        return learningPathRepository.findById(query.learningPathId().value());
    }
}
