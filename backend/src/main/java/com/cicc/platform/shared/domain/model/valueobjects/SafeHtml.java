package com.cicc.platform.shared.domain.model.valueobjects;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Safe HTML value object (decision D5).
 * <p>
 *     Rich content (lessons, introductions, menu theory) is stored as HTML limited to an allow
 *     list. It is the same list the Django application applies with {@code nh3}: headings,
 *     paragraphs, lists, tables, code, links and images. Scripts, styles and event attributes are
 *     removed. An image may only point to an encrypted attachment served by
 *     {@code /privado/<sha256>/}; any other image is removed. Links may be relative or use
 *     http, https or mailto, and get {@code rel="noopener noreferrer"}.
 * </p>
 * @param html the sanitized HTML; never null
 */
public record SafeHtml(String html) {
    private static final Pattern PRIVATE_SRC = Pattern.compile("^/privado/[0-9a-f]{64}/$");
    private static final Pattern URL_WITH_SCHEME = Pattern.compile("^\\s*([a-zA-Z][a-zA-Z0-9+.-]*):");
    private static final Set<String> URL_SCHEMES = Set.of("http", "https", "mailto");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private static final Safelist SAFELIST = new Safelist()
            .addTags("h2", "h3", "h4", "p", "ul", "ol", "li", "strong", "em", "b", "i", "a",
                    "table", "thead", "tbody", "tr", "th", "td", "blockquote", "code", "pre",
                    "br", "hr", "span", "div", "img")
            .addAttributes(":all", "class")
            .addAttributes("a", "href", "title")
            .addAttributes("img", "src", "alt")
            .preserveRelativeLinks(true);

    public SafeHtml {
        html = sanitize(html);
    }

    /**
     * Empty content.
     *
     * @return safe HTML without content
     */
    public static SafeHtml empty() {
        return new SafeHtml("");
    }

    /**
     * Whether there is no content.
     *
     * @return true when the HTML is empty
     */
    public boolean isEmpty() {
        return html.isEmpty();
    }

    /**
     * Plain text of the HTML with normalized spaces. It is what the search uses.
     *
     * @return the plain text
     */
    public String text() {
        if (html.isEmpty()) {
            return "";
        }
        var text = Jsoup.parse(html).text();
        return SPACES.matcher(text).replaceAll(" ").strip();
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        // A base URI keeps relative links; it never appears in the result.
        var cleaned = Jsoup.clean(value, "http://cicc.local", SAFELIST, outputSettings());
        Document document = Jsoup.parseBodyFragment(cleaned);
        document.outputSettings(outputSettings());
        document.select("img").forEach(image -> {
            if (!PRIVATE_SRC.matcher(image.attr("src")).matches()) {
                image.remove();
            }
        });
        document.select("a[href]").forEach(link -> {
            var matcher = URL_WITH_SCHEME.matcher(link.attr("href"));
            if (matcher.find() && !URL_SCHEMES.contains(matcher.group(1).toLowerCase(Locale.ROOT))) {
                link.removeAttr("href");
            }
        });
        document.select("a").forEach(link -> link.attr("rel", "noopener noreferrer"));
        return document.body().html().strip();
    }

    private static Document.OutputSettings outputSettings() {
        return new Document.OutputSettings()
                .prettyPrint(false)
                .escapeMode(org.jsoup.nodes.Entities.EscapeMode.base)
                .syntax(Document.OutputSettings.Syntax.html)
                .charset("UTF-8");
    }
}
