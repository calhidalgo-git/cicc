package com.cicc.platform.learning.domain.model.aggregates;

import com.cicc.platform.learning.domain.model.valueobjects.LessonId;
import com.cicc.platform.learning.domain.model.valueobjects.UserId;
import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

import java.util.Date;

/**
 * Progress aggregate root: a user completed a lesson.
 * <p>
 *     There is one record per user and lesson. Nobody deletes a progress record, not even when its
 *     lesson is removed (decision of 24-11-2026): the lesson stays protected.
 * </p>
 */
@Getter
public class Progress extends AbstractDomainAggregateRoot<Progress> {
    private Long id;
    private UserId userId;
    private LessonId lessonId;
    private Date completedAt;

    protected Progress() {
    }

    public Progress(UserId userId, LessonId lessonId) {
        this.userId = userId;
        this.lessonId = lessonId;
    }

    /**
     * Reconstitutes an existing progress record from the persistence state.
     */
    public static Progress reconstitute(Long id, UserId userId, LessonId lessonId, Date completedAt) {
        var progress = new Progress(userId, lessonId);
        progress.id = id;
        progress.completedAt = completedAt;
        return progress;
    }
}
