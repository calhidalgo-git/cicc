package com.cicc.platform.assessment.domain.model.aggregates;

import com.cicc.platform.assessment.domain.model.commands.CreateAssessmentCommand;
import com.cicc.platform.assessment.domain.model.commands.UpdateAssessmentCommand;
import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

/**
 * Assessment aggregate root.
 * <p>
 *     A timed exam of an area. It passes with {@code passScore} percent. {@code maxAttempts}
 *     limits the finished attempts of each person; 0 means no limit (decision D9).
 * </p>
 */
@Getter
public class Assessment extends AbstractDomainAggregateRoot<Assessment> {
    private Long id;
    private String title;
    private String area;
    private int minutes;
    private int passScore;
    private int maxAttempts;

    protected Assessment() {
    }

    public Assessment(CreateAssessmentCommand command) {
        this.title = command.title().strip();
        this.area = command.area().strip();
        this.minutes = command.minutes();
        this.passScore = command.passScore();
        this.maxAttempts = command.maxAttempts();
    }

    public static Assessment reconstitute(Long id, String title, String area, int minutes, int passScore, int maxAttempts) {
        var assessment = new Assessment();
        assessment.id = id;
        assessment.title = title;
        assessment.area = area;
        assessment.minutes = minutes;
        assessment.passScore = passScore;
        assessment.maxAttempts = maxAttempts;
        return assessment;
    }

    public Assessment update(UpdateAssessmentCommand command) {
        this.title = command.title().strip();
        this.area = command.area().strip();
        this.minutes = command.minutes();
        this.passScore = command.passScore();
        this.maxAttempts = command.maxAttempts();
        return this;
    }

    public boolean hasAttemptLimit() {
        return maxAttempts > 0;
    }

    /**
     * Whether a person with that many finished attempts can start another one.
     */
    public boolean allowsAnotherAttempt(long finishedAttempts) {
        return !hasAttemptLimit() || finishedAttempts < maxAttempts;
    }

    public boolean isPassedWith(double score) {
        return score >= passScore;
    }
}
