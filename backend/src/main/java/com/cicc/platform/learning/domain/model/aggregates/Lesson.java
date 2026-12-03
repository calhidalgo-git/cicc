package com.cicc.platform.learning.domain.model.aggregates;

import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;
import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import com.cicc.platform.shared.domain.model.valueobjects.SafeHtml;
import lombok.Getter;

/**
 * Lesson aggregate root.
 * <p>
 *     A lesson belongs to one learning path and has a unique position in it. The content is safe
 *     HTML; {@code body} is its plain text and is what the search uses. When there is no HTML the
 *     plain text can be written directly.
 * </p>
 * <p>
 *     {@code officialKey} marks the lessons of the official courses as {@code <slug>:<position>}.
 *     Only the course loader writes it, and a lesson of your own never has it (decision of
 *     24-11-2026). It is null for every other lesson.
 * </p>
 */
@Getter
public class Lesson extends AbstractDomainAggregateRoot<Lesson> {
    private Long id;
    private LearningPathId learningPathId;
    private String title;
    private SafeHtml bodyHtml;
    private String body;
    private int position;
    private String officialKey;

    protected Lesson() {
    }

    /**
     * Creates a lesson.
     *
     * @param learningPathId the path it belongs to
     * @param title the title
     * @param bodyHtml the content in HTML (sanitized)
     * @param body the plain text, used only when there is no HTML
     * @param position the position in the path
     */
    public Lesson(LearningPathId learningPathId, String title, String bodyHtml, String body, int position) {
        this.learningPathId = learningPathId;
        this.title = title;
        this.position = position;
        this.officialKey = null;
        replaceContent(bodyHtml, body);
    }

    /**
     * Creates an official lesson of a course loaded from the project content.
     */
    public static Lesson official(LearningPathId learningPathId, String title, String bodyHtml, int position, String officialKey) {
        var lesson = new Lesson(learningPathId, title, bodyHtml, "", position);
        lesson.officialKey = officialKey;
        return lesson;
    }

    /**
     * Reconstitutes an existing lesson from the persistence state.
     */
    public static Lesson reconstitute(Long id, LearningPathId learningPathId, String title, SafeHtml bodyHtml,
                                      String body, int position, String officialKey) {
        var lesson = new Lesson();
        lesson.id = id;
        lesson.learningPathId = learningPathId;
        lesson.title = title;
        lesson.bodyHtml = bodyHtml;
        lesson.body = body;
        lesson.position = position;
        lesson.officialKey = officialKey;
        return lesson;
    }

    /**
     * Updates title, content and position. The official mark is kept.
     */
    public Lesson update(String title, String bodyHtml, String body, int position) {
        this.title = title;
        this.position = position;
        replaceContent(bodyHtml, body);
        return this;
    }

    /**
     * Whether it is an official lesson of a course.
     *
     * @return true when it has an official mark
     */
    /**
     * Moves the lesson to another path. An official lesson never leaves its course, because the
     * seeding of the official courses would create it again there.
     *
     * @param learningPathId the destination path
     * @param position the position there
     * @return the lesson in its new path
     */
    public Lesson moveTo(LearningPathId learningPathId, int position) {
        if (isOfficial()) {
            throw new IllegalStateException("An official lesson stays in its course");
        }
        this.learningPathId = learningPathId;
        this.position = position;
        return this;
    }

    public boolean isOfficial() {
        return officialKey != null;
    }

    private void replaceContent(String bodyHtml, String body) {
        this.bodyHtml = new SafeHtml(bodyHtml);
        this.body = this.bodyHtml.isEmpty() ? (body == null ? "" : body.strip()) : this.bodyHtml.text();
    }
}
