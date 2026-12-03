package com.cicc.platform.content.domain.model.entities;

import com.cicc.platform.shared.domain.model.valueobjects.SafeHtml;
import lombok.Getter;

/**
 * A block of theory of a section page, shown in the order of {@code position}.
 */
@Getter
public class SectionBlock {
    private Long id;
    private String title;
    private SafeHtml bodyHtml;
    private String body;
    private int position;

    public SectionBlock(Long id, String title, String bodyHtml, int position) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("validation.section-block.title.blank");
        }
        if (title.length() > 200) {
            throw new IllegalArgumentException("validation.section-block.title.length");
        }
        this.id = id;
        this.title = title.strip();
        this.bodyHtml = new SafeHtml(bodyHtml);
        this.body = this.bodyHtml.text();
        this.position = position;
    }
}
