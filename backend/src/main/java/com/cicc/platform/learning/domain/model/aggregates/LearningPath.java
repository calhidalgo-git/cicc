package com.cicc.platform.learning.domain.model.aggregates;

import com.cicc.platform.learning.domain.model.commands.CreateLearningPathCommand;
import com.cicc.platform.learning.domain.model.commands.UpdateLearningPathCommand;
import com.cicc.platform.learning.domain.model.valueobjects.Slug;
import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import com.cicc.platform.shared.domain.model.valueobjects.SafeHtml;
import lombok.Getter;

/**
 * Learning path aggregate root.
 * <p>
 *     A course made of ordered lessons. The three official courses (Fundamentos QA, QA Avanzado
 *     and Certificación de un Requerimiento) are loaded from the project content and marked as
 *     official: their slug cannot change, so their address always works (decision D4).
 * </p>
 */
@Getter
public class LearningPath extends AbstractDomainAggregateRoot<LearningPath> {
    private Long id;
    private Slug slug;
    private String title;
    private String area;
    private String description;
    private SafeHtml introHtml;
    private int position;
    private boolean official;
    private String topic;

    protected LearningPath() {
    }

    /**
     * Creates a local learning path.
     *
     * @param command the creation command
     * @param slug the unique slug chosen by the command service
     */
    public LearningPath(CreateLearningPathCommand command, Slug slug) {
        this.slug = slug;
        this.title = command.title();
        this.area = command.area();
        this.description = command.description();
        this.introHtml = new SafeHtml(command.introHtml());
        this.position = command.position();
        this.official = false;
    }

    /**
     * Creates an official course from the project content.
     */
    public static LearningPath official(Slug slug, String title, String area, String description, String introHtml, int position) {
        var path = new LearningPath();
        path.slug = slug;
        path.title = title;
        path.area = area;
        path.description = description;
        path.introHtml = new SafeHtml(introHtml);
        path.position = position;
        path.official = true;
        return path;
    }

    /**
     * Reconstitutes an existing learning path from the persistence state.
     */
    public static LearningPath reconstitute(Long id, Slug slug, String title, String area, String description,
                                            SafeHtml introHtml, int position, boolean official, String topic) {
        var path = new LearningPath();
        path.id = id;
        path.slug = slug;
        path.title = title;
        path.area = area;
        path.description = description;
        path.introHtml = introHtml;
        path.position = position;
        path.official = official;
        path.topic = topic;
        return path;
    }

    /**
     * Places the path in a topic of the knowledge of the area, inside the library, or takes it
     * out with null.
     *
     * @param topic the slug of the topic
     * @return the path
     */
    public LearningPath assignTopic(String topic) {
        this.topic = topic;
        return this;
    }

    /**
     * Whether applying the command would change the address of an official course.
     *
     * @param newSlug the requested slug
     * @return true when this path is official and the slug would change
     */
    public boolean wouldLeaveOfficialSlug(Slug newSlug) {
        return official && !slug.equals(newSlug);
    }

    /**
     * Updates the editable data.
     *
     * @param command the update command
     * @param newSlug the slug to keep or the new one
     * @return the updated path
     */
    public LearningPath update(UpdateLearningPathCommand command, Slug newSlug) {
        if (wouldLeaveOfficialSlug(newSlug)) {
            throw new IllegalStateException("The slug of an official course cannot change");
        }
        this.slug = newSlug;
        this.title = command.title();
        this.area = command.area();
        this.description = command.description();
        this.introHtml = new SafeHtml(command.introHtml());
        this.position = command.position();
        return this;
    }
}
