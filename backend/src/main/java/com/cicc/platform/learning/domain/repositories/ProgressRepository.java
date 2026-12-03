package com.cicc.platform.learning.domain.repositories;

import com.cicc.platform.learning.domain.model.aggregates.Progress;
import com.cicc.platform.learning.domain.model.valueobjects.LessonId;
import com.cicc.platform.learning.domain.model.valueobjects.UserId;

import java.util.Set;

/**
 * Progress repository port. There is no delete: progress records are never removed.
 */
public interface ProgressRepository {
    boolean existsByUserIdAndLessonId(UserId userId, LessonId lessonId);

    Set<Long> findCompletedLessonIdsByUserId(UserId userId);

    Progress save(Progress progress);
}
