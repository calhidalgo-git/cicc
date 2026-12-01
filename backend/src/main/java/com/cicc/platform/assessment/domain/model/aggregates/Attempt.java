package com.cicc.platform.assessment.domain.model.aggregates;

import com.cicc.platform.assessment.domain.model.valueobjects.QuestionSnapshot;
import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Attempt aggregate root: a person taking an assessment.
 * <p>
 *     It keeps a copy of its questions (decision D8) and the answers by question id. It ends when
 *     the person submits it or when the deadline passes; then it is graded and never changes again.
 *     A person has at most one open attempt per assessment (decision D9).
 * </p>
 */
@Getter
public class Attempt extends AbstractDomainAggregateRoot<Attempt> {
    private Long id;
    private Long userId;
    private Long assessmentId;
    private Instant startedAt;
    private Instant deadline;
    private Map<String, Integer> answers;
    private boolean finished;
    private double score;
    private List<QuestionSnapshot> snapshot;

    protected Attempt() {
    }

    /**
     * Starts an attempt with a copy of the current questions.
     */
    public static Attempt start(Long userId, Assessment assessment, List<Question> questions, Instant now) {
        if (questions.isEmpty()) {
            throw new IllegalStateException("An assessment without questions cannot be started");
        }
        var attempt = new Attempt();
        attempt.userId = userId;
        attempt.assessmentId = assessment.getId();
        attempt.startedAt = now;
        attempt.deadline = now.plus(Duration.ofMinutes(assessment.getMinutes()));
        attempt.answers = new HashMap<>();
        attempt.finished = false;
        attempt.score = 0;
        attempt.snapshot = questions.stream().map(Question::snapshot).toList();
        return attempt;
    }

    public static Attempt reconstitute(Long id, Long userId, Long assessmentId, Instant startedAt, Instant deadline,
                                       Map<String, Integer> answers, boolean finished, double score, List<QuestionSnapshot> snapshot) {
        var attempt = new Attempt();
        attempt.id = id;
        attempt.userId = userId;
        attempt.assessmentId = assessmentId;
        attempt.startedAt = startedAt;
        attempt.deadline = deadline;
        attempt.answers = new HashMap<>(answers);
        attempt.finished = finished;
        attempt.score = score;
        attempt.snapshot = List.copyOf(snapshot);
        return attempt;
    }

    public boolean isExpired(Instant now) {
        return !finished && !now.isBefore(deadline);
    }

    public boolean isOwnedBy(Long userId) {
        return this.userId.equals(userId);
    }

    /**
     * Whether the answers point to questions of the copy and to existing options.
     */
    public boolean acceptsAnswers(Map<String, Integer> candidate) {
        if (candidate == null) {
            return false;
        }
        for (var entry : candidate.entrySet()) {
            var question = snapshot.stream().filter(q -> q.id().toString().equals(entry.getKey())).findFirst();
            if (question.isEmpty() || entry.getValue() == null
                    || entry.getValue() < 0 || entry.getValue() >= question.get().options().size()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Replaces the answers of an open attempt.
     */
    public Attempt saveAnswers(Map<String, Integer> newAnswers) {
        if (finished) {
            throw new IllegalStateException("The attempt is closed");
        }
        if (!acceptsAnswers(newAnswers)) {
            throw new IllegalArgumentException("validation.attempt.answers.invalid");
        }
        this.answers = new HashMap<>(newAnswers);
        return this;
    }

    /**
     * Grades with the copy of the questions and closes the attempt. Doing it twice changes nothing.
     */
    public Attempt finish() {
        if (finished) {
            return this;
        }
        long right = snapshot.stream()
                .filter(question -> Integer.valueOf(question.correct()).equals(answers.get(question.id().toString())))
                .count();
        this.score = snapshot.isEmpty() ? 0 : Math.round(1000.0 * right / snapshot.size()) / 10.0;
        this.finished = true;
        return this;
    }
}
