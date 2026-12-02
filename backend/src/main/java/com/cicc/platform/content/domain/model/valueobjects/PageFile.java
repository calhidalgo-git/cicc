package com.cicc.platform.content.domain.model.valueobjects;

import java.util.List;

/**
 * The theory of a section read from a file ({@code <slug>.md} or {@code <slug>.html}).
 *
 * @param slug the section, taken from the file name
 * @param fileName the name of the file, for the messages
 * @param title the title, or empty to use the name in the menu
 * @param introHtml the introduction: everything before the first block
 * @param blocks title and HTML of each block, in order
 * @param hash SHA-256 of the file
 */
public record PageFile(String slug, String fileName, String title, String introHtml, List<String[]> blocks, String hash) {
    public PageFile {
        title = title == null ? "" : title;
        introHtml = introHtml == null ? "" : introHtml;
        blocks = blocks == null ? List.of() : List.copyOf(blocks);
        for (var block : blocks) {
            if (block[0] == null || block[0].isBlank()) {
                throw new IllegalArgumentException("%s: hay un bloque sin título.".formatted(fileName));
            }
        }
    }
}
