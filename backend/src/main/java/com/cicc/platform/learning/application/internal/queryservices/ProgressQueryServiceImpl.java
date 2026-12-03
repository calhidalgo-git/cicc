package com.cicc.platform.learning.application.internal.queryservices;

import com.cicc.platform.learning.application.queryservices.ProgressQueryService;
import com.cicc.platform.learning.domain.model.queries.GetCompletedLessonIdsByUserIdQuery;
import com.cicc.platform.learning.domain.repositories.ProgressRepository;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class ProgressQueryServiceImpl implements ProgressQueryService {
    private final ProgressRepository progressRepository;

    public ProgressQueryServiceImpl(ProgressRepository progressRepository) {
        this.progressRepository = progressRepository;
    }

    @Override
    public Set<Long> handle(GetCompletedLessonIdsByUserIdQuery query) {
        return progressRepository.findCompletedLessonIdsByUserId(query.userId());
    }
}
