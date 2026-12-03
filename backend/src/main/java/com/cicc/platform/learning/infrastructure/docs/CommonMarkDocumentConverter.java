package com.cicc.platform.learning.infrastructure.docs;

import com.cicc.platform.learning.application.internal.outboundservices.docs.DocumentConverter;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Port of {@code hub/services/docs_import.py}: the Markdown that pandoc made from the documents
 * of the area becomes lesson HTML.
 * <ul>
 *     <li>Passwords ({@code Clave: valor}, columns PASSWORD or CLAVE, the word alone with the value
 *     in the next line, and the exact values of {@code protect}) are encrypted and replaced by
 *     {@code ⟦secreto:N⟧}.</li>
 *     <li>Images are encrypted and point to {@code /privado/<sha256>/}. No image outside the
 *     source folder is read.</li>
 *     <li>Headings go from h2 to h4, because the title of the lesson is the h1 of the page.</li>
 * </ul>
 * The detection works by patterns, the same as in Django: after importing, review the lessons
 * with credentials and add to {@code protect} any password that escaped.
 */
@Component
public class CommonMarkDocumentConverter implements DocumentConverter {
    private static final Pattern FRONTMATTER = Pattern.compile("\\A---\\s*\\n.*?\\n---\\s*\\n", Pattern.DOTALL);
    private static final Pattern SOURCE_LINE = Pattern.compile("^>\\s*Fuente original:.*$", Pattern.MULTILINE);
    private static final Pattern MD_IMAGE = Pattern.compile("!\\[([^\\]]*)\\]\\(<?([^)>\\s]+)>?(?:\\s+\"[^\"]*\")?\\)");
    private static final Pattern HTML_IMAGE = Pattern.compile("<img\\b[^>]*?\\bsrc=\"([^\"]+)\"[^>]*?/?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern FENCE = Pattern.compile("^\\s*(```|~~~)");
    /**
     * Escapes that pandoc adds. {@code \|} and {@code \<} are left to CommonMark, which reads them
     * as a literal pipe inside a table and as a literal {@code <} instead of an HTML tag.
     */
    private static final Pattern PANDOC_ESCAPE = Pattern.compile("\\\\([$\"'@&%~^=\\\\])");
    private static final Pattern SECRET = Pattern.compile(
            "(?iu)\\b(password|contraseña|contrasena|passwd|pass|pwd|clave)"
                    + "(\\s*\\**\\s*[:=]\\s*\\**\\s*)"
                    + "([^\\s*|<>`]+)"
                    + "(?:(\\s+o\\s+)([^\\s*|<>`]+))?");
    private static final Pattern SPACED_SECRET = Pattern.compile(
            "(?iu)\\b(password|contraseña|contrasena|clave|pwd)(\\s+)"
                    + "(?!(?:de|del|la|el|es|y|o|para|con)\\b)"
                    + "(?=[^\\s|<>`]*\\d)(?=[^\\s|<>`]*[a-z])([^\\s|<>`⟦]{4,})");
    private static final Pattern LONE_KEYWORD = Pattern.compile("(?iu)^[\\s>*_-]*(password|contraseña|contrasena|clave|pwd)[\\s:*_]*$");
    private static final Pattern SECRET_HEADER = Pattern.compile("(?iu)^\\s*(password|contraseña|contrasena|clave|pass|pwd)\\s*$");
    private static final Pattern LONE_VALUE = Pattern.compile("^([\\s>*_]*)([^\\s⟦]+?)([\\s*_]*)$");
    private static final Pattern SEPARATOR_CELL = Pattern.compile("^[-: ]*$");
    private static final Pattern H1 = Pattern.compile("<(/?)h1\\b");
    private static final Pattern H5_H6 = Pattern.compile("<(/?)h[56]\\b");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    /** Words that follow «Clave:» without being a password («Clave: Solicitar a …»). */
    private static final Set<String> NOT_SECRETS = Set.of(
            "solicitar", "solicitarla", "ver", "usar", "tu", "su", "el", "la", "de", "del",
            "actual", "nueva", "dinámica", "dinamica", "pedir");

    private final Parser parser;
    private final HtmlRenderer renderer;

    public CommonMarkDocumentConverter() {
        var extensions = List.of(TablesExtension.create());
        this.parser = Parser.builder().extensions(extensions).build();
        this.renderer = HtmlRenderer.builder().extensions(extensions).build();
    }

    @Override
    public ConvertedDocument convert(Path markdownFile, Path sourceRoot, String context, ContentProtector protector) {
        String text;
        try {
            text = Files.readString(markdownFile, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer %s".formatted(markdownFile), e);
        }
        if (text.startsWith("﻿")) {
            text = text.substring(1);
        }
        var run = new Run(markdownFile, sourceRoot.toAbsolutePath().normalize(), context, protector);
        var prepared = run.prepare(text.replace("\r\n", "\n"));
        var html = headings(render(prepared.body()));
        var fileName = markdownFile.getFileName().toString();
        var stem = fileName.contains(".") ? fileName.substring(0, fileName.lastIndexOf('.')) : fileName;
        var title = prettyTitle(prepared.title().isEmpty() ? stem : prepared.title());
        return new ConvertedDocument(title, html, List.copyOf(run.missingImages));
    }

    @Override
    public String render(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return "";
        }
        return renderer.render(parser.parse(markdown));
    }

    /**
     * Same as {@code pretty_title} in Django: underscores become spaces and spaces collapse.
     */
    static String prettyTitle(String value) {
        return SPACES.matcher(value.replace('_', ' ').strip()).replaceAll(" ");
    }

    private static String headings(String html) {
        var shifted = H1.matcher(html).replaceAll("<$1h2");
        return H5_H6.matcher(shifted).replaceAll("<$1h4");
    }

    /**
     * {@link Matcher#replaceAll(Function)} reads {@code $} and {@code \} in what the function
     * returns; passwords have them, so every replacement is quoted.
     */
    private static String replace(Pattern pattern, String line, Function<MatchResult, String> replacement) {
        return pattern.matcher(line).replaceAll(match -> Matcher.quoteReplacement(replacement.apply(match)));
    }

    /**
     * Natural order of the file names, like {@code natural_key} in Django: numbers compare as numbers.
     */
    public static final Comparator<Path> NATURAL_ORDER = (left, right) -> {
        var a = naturalTokens(left.getFileName().toString());
        var b = naturalTokens(right.getFileName().toString());
        for (int i = 0; i < Math.min(a.size(), b.size()); i++) {
            int compared;
            if (i % 2 == 0) {
                compared = a.get(i).compareTo(b.get(i));
            } else {
                compared = new java.math.BigInteger(a.get(i)).compareTo(new java.math.BigInteger(b.get(i)));
            }
            if (compared != 0) {
                return compared;
            }
        }
        return Integer.compare(a.size(), b.size());
    };

    private static List<String> naturalTokens(String name) {
        var tokens = new ArrayList<String>();
        var matcher = Pattern.compile("(\\d+)").matcher(name);
        int last = 0;
        while (matcher.find()) {
            tokens.add(name.substring(last, matcher.start()).toLowerCase(Locale.ROOT));
            tokens.add(matcher.group(1));
            last = matcher.end();
        }
        tokens.add(name.substring(last).toLowerCase(Locale.ROOT));
        return tokens;
    }

    /**
     * The conversion of one document: keeps the state between lines (code blocks, tables with a
     * password column, a keyword alone waiting for its value).
     */
    private static final class Run {
        private final Path markdownFile;
        private final Path sourceRoot;
        private final String context;
        private final ContentProtector protector;
        private final List<String> always;
        private final List<String> missingImages = new ArrayList<>();

        private Run(Path markdownFile, Path sourceRoot, String context, ContentProtector protector) {
            this.markdownFile = markdownFile;
            this.sourceRoot = sourceRoot;
            this.context = context;
            this.protector = protector;
            this.always = protector.alwaysProtected();
        }

        private Prepared prepare(String text) {
            text = FRONTMATTER.matcher(text).replaceFirst("");
            text = SOURCE_LINE.matcher(text).replaceAll("");
            var lines = new ArrayList<>(List.of(text.split("\n", -1)));
            var title = "";
            for (int index = 0; index < lines.size(); index++) {
                var line = lines.get(index);
                if (line.startsWith("# ")) {
                    title = line.substring(2).strip();
                    lines.remove(index);
                    break;
                }
                if (!line.isBlank()) {
                    break;
                }
            }
            var out = new ArrayList<String>();
            var inFence = false;
            Set<Integer> secretColumns = null;
            Set<Integer> tabColumns = null;
            var pendingValue = false;
            for (var line : lines) {
                if (pendingValue && !stripChars(line, " >\t").isEmpty()) {
                    pendingValue = false;
                    if (!FENCE.matcher(line).find()) {
                        out.add(maskLoneValue(line));
                        continue;
                    }
                }
                if (LONE_KEYWORD.matcher(line).matches()) {
                    pendingValue = true;
                    out.add(line);
                    continue;
                }
                var tabbed = maskTabbed(line, tabColumns);
                line = tabbed.line();
                tabColumns = tabbed.columns();
                if (FENCE.matcher(line).find()) {
                    inFence = !inFence;
                    out.add(line);
                    continue;
                }
                if (!inFence) {
                    line = PANDOC_ESCAPE.matcher(line).replaceAll("$1");
                    line = replace(MD_IMAGE, line, match -> resolveImage(match.group(2), match.group(1)));
                    line = replace(HTML_IMAGE, line, match -> match.group(1).startsWith("/privado/")
                            ? match.group()
                            : resolveImage(match.group(1), ""));
                    var table = maskTable(line, secretColumns);
                    line = table.line();
                    secretColumns = table.columns();
                }
                out.add(maskSecrets(line));
            }
            return new Prepared(title, String.join("\n", out));
        }

        private String resolveImage(String src, String alt) {
            var target = markdownFile.getParent().resolve(src.replace("%20", " ")).toAbsolutePath().normalize();
            if (!target.startsWith(sourceRoot) || target.equals(sourceRoot) || !Files.isRegularFile(target)) {
                missingImages.add("%s: %s".formatted(markdownFile.getFileName(), src));
                return "<em>[imagen no disponible]</em>";
            }
            byte[] content;
            try {
                content = Files.readAllBytes(target);
            } catch (IOException e) {
                missingImages.add("%s: %s".formatted(markdownFile.getFileName(), src));
                return "<em>[imagen no disponible]</em>";
            }
            var key = protector.storeImage(content, target.getFileName().toString());
            var cleanAlt = alt.replace("\"", "").strip();
            return "<img src=\"/privado/%s/\" alt=\"%s\" />".formatted(key, cleanAlt.isEmpty() ? "Imagen del procedimiento" : cleanAlt);
        }

        private String protect(String value) {
            return protector.protectSecret(value, context);
        }

        private String maskSecrets(String line) {
            for (var value : always) {
                if (line.contains(value)) {
                    line = line.replace(value, protect(value));
                }
            }
            line = replace(SECRET, line, match -> {
                var value = match.group(3);
                var bare = stripChars(value.toLowerCase(Locale.ROOT), ".,;:");
                if (NOT_SECRETS.contains(bare) || value.length() < 3) {
                    return match.group();
                }
                var result = match.group(1) + match.group(2) + protect(value);
                if (match.group(5) != null) {
                    result += match.group(4) + protect(match.group(5));
                }
                return result;
            });
            return replace(SPACED_SECRET, line, match -> match.group(1) + match.group(2) + protect(match.group(3)));
        }

        /** Line after «Contraseña» alone: when it is a single value, it is encrypted. */
        private String maskLoneValue(String line) {
            var match = LONE_VALUE.matcher(line);
            if (!match.matches() || match.group(2).length() < 3) {
                return line;
            }
            return match.group(1) + protect(match.group(2)) + match.group(3);
        }

        /** Plain-text table separated by tabs with a CONTRASEÑA or CLAVE column. */
        private Masked maskTabbed(String line, Set<Integer> columns) {
            if (!line.contains("\t")) {
                return new Masked(line, null);
            }
            var cells = line.split("\t", -1);
            if (columns == null) {
                var found = new TreeSet<Integer>();
                for (int i = 0; i < cells.length; i++) {
                    if (SECRET_HEADER.matcher(cells[i]).matches()) {
                        // Without empty cells the header counts its columns like the data rows.
                        int position = 0;
                        for (int j = 0; j < i; j++) {
                            if (!cells[j].isBlank()) {
                                position++;
                            }
                        }
                        found.add(position);
                    }
                }
                return new Masked(line, found.isEmpty() ? null : found);
            }
            var values = new ArrayList<Integer>();
            for (int i = 0; i < cells.length; i++) {
                if (!cells[i].isBlank()) {
                    values.add(i);
                }
            }
            for (var column : columns) {
                if (column < values.size()) {
                    int index = values.get(column);
                    cells[index] = protect(cells[index].strip());
                }
            }
            return new Masked(String.join("\t", cells), columns);
        }

        /** In a table with a PASSWORD or CLAVE column, encrypts the content of that column. */
        private Masked maskTable(String line, Set<Integer> columns) {
            var stripped = line.strip();
            if (!stripped.startsWith("|")) {
                return new Masked(line, null);
            }
            var cells = stripChars(stripped, "|").split("\\|", -1);
            if (columns == null) {
                var found = new HashSet<Integer>();
                for (int i = 0; i < cells.length; i++) {
                    if (SECRET_HEADER.matcher(cells[i]).matches()) {
                        found.add(i);
                    }
                }
                return new Masked(line, found.isEmpty() ? null : found);
            }
            var separator = true;
            for (var cell : cells) {
                if (!SEPARATOR_CELL.matcher(cell).matches()) {
                    separator = false;
                    break;
                }
            }
            if (separator) {
                return new Masked(line, columns);
            }
            for (var i : columns) {
                if (i < cells.length && !cells[i].isBlank()) {
                    cells[i] = " " + protect(cells[i].strip()) + " ";
                }
            }
            return new Masked("|" + String.join("|", cells) + "|", columns);
        }

        private record Prepared(String title, String body) {
        }

        private record Masked(String line, Set<Integer> columns) {
        }
    }

    /** Python's {@code str.strip(chars)}. */
    private static String stripChars(String value, String chars) {
        int start = 0;
        int end = value.length();
        while (start < end && chars.indexOf(value.charAt(start)) >= 0) {
            start++;
        }
        while (end > start && chars.indexOf(value.charAt(end - 1)) >= 0) {
            end--;
        }
        return value.substring(start, end);
    }

    /**
     * Media type of an image from its name.
     *
     * @param fileName the name of the file
     * @return the media type, or {@code application/octet-stream}
     */
    public static String contentTypeOf(String fileName) {
        var lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        var guessed = URLConnection.guessContentTypeFromName(fileName);
        return guessed == null ? "application/octet-stream" : guessed;
    }
}
