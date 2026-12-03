package com.cicc.platform.library.domain.model.commands;

import com.cicc.platform.library.domain.model.valueobjects.ResourceKinds;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Validation shared by the create and update resource commands.
 */
final class ResourceCommandRules {
    private ResourceCommandRules() {
    }

    static void validate(String title, String kind, String description, String url) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("validation.resource.title.blank");
        }
        if (title.length() > 200) {
            throw new IllegalArgumentException("validation.resource.title.length");
        }
        if (kind != null && kind.length() > ResourceKinds.MAX_LENGTH) {
            throw new IllegalArgumentException("validation.resource.kind.length");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("validation.resource.description.blank");
        }
        if (url != null && !url.isBlank() && !isWebUrl(url.strip())) {
            throw new IllegalArgumentException("validation.resource.url.format");
        }
    }

    private static boolean isWebUrl(String value) {
        try {
            var uri = new URI(value);
            var scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            return (scheme.equals("http") || scheme.equals("https")) && uri.getHost() != null && value.length() <= 200;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
