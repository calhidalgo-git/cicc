package com.cicc.platform.learning.interfaces.acl;

import com.cicc.platform.learning.application.queryservices.LearningPathQueryService;
import com.cicc.platform.learning.domain.model.queries.GetLearningPathByIdQuery;
import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Learning context facade for the other contexts.
 */
@Service
public class LearningContextFacade {
    private final LearningPathQueryService learningPathQueryService;

    public LearningContextFacade(LearningPathQueryService learningPathQueryService) {
        this.learningPathQueryService = learningPathQueryService;
    }

    /**
     * Slug and title of a learning path.
     *
     * @param learningPathId the id
     * @return the summary, or empty when the path does not exist
     */
    public Optional<LearningPathSummary> fetchLearningPathSummary(Long learningPathId) {
        if (learningPathId == null || learningPathId <= 0) {
            return Optional.empty();
        }
        return learningPathQueryService.handle(new GetLearningPathByIdQuery(new LearningPathId(learningPathId)))
                .map(path -> new LearningPathSummary(path.getId(), path.getSlug().value(), path.getTitle()));
    }

    public record LearningPathSummary(Long id, String slug, String title) {
    }
}
