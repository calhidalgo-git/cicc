package com.cicc.platform.learning.domain.model.valueobjects;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Slug value object: the stable address of a learning path ({@code /rutas/<slug>/}).
 * <p>
 *     Same rules as Django's {@code SlugField} and {@code slugify}: letters, digits, hyphens and
 *     underscores, at most 200 characters. Navigation never depends on titles (decision D6).
 * </p>
 * @param value the slug
 */
public record Slug(String value) {
    public static final int MAX_LENGTH = 200;
    private static final Pattern VALID = Pattern.compile("^[-a-zA-Z0-9_]+$");
    private static final Pattern NOT_WORD = Pattern.compile("[^\\w\\s-]");
    private static final Pattern SEPARATORS = Pattern.compile("[-\\s]+");

    public Slug {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("validation.learning-path.slug.blank");
        }
        if (value.length() > MAX_LENGTH || !VALID.matcher(value).matches()) {
            throw new IllegalArgumentException("validation.learning-path.slug.format");
        }
    }

    /**
     * Builds a slug from a title, like Django's {@code slugify}: accents are removed, the text is
     * lowercased and spaces become hyphens. Uses {@code ruta} when nothing is left.
     *
     * @param title the title
     * @return the slug base, at most 190 characters so a suffix like {@code -2} fits
     */
    public static Slug fromTitle(String title) {
        var ascii = Normalizer.normalize(title == null ? "" : title, Normalizer.Form.NFKD)
                .replaceAll("[^\\p{ASCII}]", "");
        var cleaned = NOT_WORD.matcher(ascii.toLowerCase(Locale.ROOT)).replaceAll("");
        var slug = SEPARATORS.matcher(cleaned).replaceAll("-").replaceAll("^[-_]+|[-_]+$", "");
        if (slug.length() > 190) {
            slug = slug.substring(0, 190);
        }
        return new Slug(slug.isEmpty() ? "ruta" : slug);
    }

    /**
     * The same slug with a numeric suffix, used when the base is taken.
     *
     * @param number the suffix, starting at 2
     * @return the slug {@code <value>-<number>}
     */
    public Slug withSuffix(int number) {
        return new Slug(value + "-" + number);
    }
}
