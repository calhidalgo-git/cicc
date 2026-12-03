package com.cicc.platform.learning.domain.model.commands;

/**
 * Create learning path command.
 *
 * @param title the title, at most 200 characters
 * @param slug the address; generated from the title when empty
 * @param area the area (Mainframe, Distribuido, Transversal...), at most 20 characters
 * @param description the description shown in the catalog
 * @param introHtml the introduction in HTML (sanitized); may be empty
 * @param position the order in listings
 */
public record CreateLearningPathCommand(String title, String slug, String area, String description, String introHtml, int position) {
    public CreateLearningPathCommand {
        LearningPathCommandRules.validate(title, area, description);
    }
}
