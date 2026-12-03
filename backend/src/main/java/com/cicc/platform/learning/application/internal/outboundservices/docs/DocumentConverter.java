package com.cicc.platform.learning.application.internal.outboundservices.docs;

import java.nio.file.Path;
import java.util.List;

/**
 * Converts a Markdown document of the area into lesson HTML, protecting passwords and images.
 */
public interface DocumentConverter {
    /**
     * Converts one document.
     *
     * @param markdownFile the document
     * @param sourceRoot the folder of the documents; no image outside it is read
     * @param context where the passwords come from, kept with each secret
     * @param protector stores the passwords and images encrypted
     * @return the title, the HTML and the images that were not found
     */
    ConvertedDocument convert(Path markdownFile, Path sourceRoot, String context, ContentProtector protector);

    /**
     * Renders plain Markdown (the introduction of a course) without protecting anything.
     *
     * @param markdown the text
     * @return the HTML
     */
    String render(String markdown);

    /**
     * Stores protected content and returns how to refer to it.
     */
    interface ContentProtector {
        /**
         * @param value the password
         * @param context where it was found
         * @return the mark that replaces it in the text
         */
        String protectSecret(String value, String context);

        /**
         * @param content the bytes of the image
         * @param fileName its name, to guess the media type
         * @return the key of the encrypted image
         */
        String storeImage(byte[] content, String fileName);

        /**
         * @return exact values that are always encrypted (the {@code protect} list), longest
         *         first so a value does not hide another one that contains it
         */
        default List<String> alwaysProtected() {
            return List.of();
        }
    }

    /**
     * A converted document.
     *
     * @param title the first {@code # Title}, or the file name
     * @param html the lesson HTML, with headings from h2 to h4
     * @param missingImages images referenced but not found, as {@code file: src}
     */
    record ConvertedDocument(String title, String html, List<String> missingImages) {
    }
}
