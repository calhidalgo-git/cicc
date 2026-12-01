package com.cicc.platform.content.domain.model.commands;

import java.util.List;

/**
 * Update section page command: what an editor writes as the theory of a section.
 *
 * @param slug the section
 * @param title the title, at most 200 characters
 * @param introHtml the introduction in HTML (sanitized)
 * @param blocks the blocks in order; each one needs a title
 */
public record UpdateSectionPageCommand(String slug, String title, String introHtml, List<Block> blocks) {
    public UpdateSectionPageCommand {
        if (slug == null || slug.isBlank()) {
            throw new IllegalArgumentException("validation.section-page.slug.blank");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("validation.section-page.title.blank");
        }
        if (title.length() > 200) {
            throw new IllegalArgumentException("validation.section-page.title.length");
        }
        blocks = blocks == null ? List.of() : List.copyOf(blocks);
        for (var block : blocks) {
            if (block == null || block.title() == null || block.title().isBlank()) {
                throw new IllegalArgumentException("validation.section-block.title.blank");
            }
            if (block.title().length() > 200) {
                throw new IllegalArgumentException("validation.section-block.title.length");
            }
        }
    }

    public record Block(String title, String bodyHtml) {
    }
}
