package com.cicc.platform.content.infrastructure.pages;

import com.cicc.platform.content.domain.model.valueobjects.PageFile;
import org.jsoup.parser.Parser;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Port of {@code hub/services/pages.py}: a theory file becomes title, introduction and blocks.
 * <ul>
 *     <li>Markdown: {@code # Título} is the title, what comes before the first {@code ##} is the
 *     introduction and each {@code ##} opens a block. It is a simple Markdown (paragraphs, {@code ###},
 *     lists with {@code -} or {@code 1.}, bold, italics, code and links), and HTML written inside it
 *     is shown as text.</li>
 *     <li>HTML: {@code <h1>} is the title, what comes before the first {@code <h2>} is the
 *     introduction and each {@code <h2>} opens a block. It is sanitized when saved.</li>
 * </ul>
 */
public final class PageFileParser {
    private static final Pattern H1_HTML = Pattern.compile("<h1[^>]*>(.*?)</h1>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern H2_HTML = Pattern.compile("<h2[^>]*>(.*?)</h2>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern TAG = Pattern.compile("<[^>]+>");
    private static final Pattern ORDERED = Pattern.compile("^\\d+[.)]\\s+");
    private static final Pattern CODE = Pattern.compile("`([^`]+)`");
    private static final Pattern BOLD = Pattern.compile("\\*\\*(.+?)\\*\\*");
    private static final Pattern ITALIC = Pattern.compile("(?<![\\w*])\\*(?!\\s)(.+?)(?<!\\s)\\*(?![\\w*])", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]+)\\]\\(((?:https?://|mailto:)[^)\\s]+)\\)");

    private PageFileParser() {
    }

    /**
     * Reads one file.
     *
     * @param fileName the name, {@code <slug>.md} or {@code <slug>.html}
     * @param text its content
     * @return the page of theory
     */
    public static PageFile parse(String fileName, String text) {
        if (text.startsWith("﻿")) {
            text = text.substring(1);
        }
        var slug = fileName.substring(0, fileName.lastIndexOf('.'));
        var hash = sha256(text);
        var normalized = text.replace("\r\n", "\n");
        return fileName.endsWith(".md") ? splitMarkdown(slug, fileName, normalized, hash) : splitHtml(slug, fileName, normalized, hash);
    }

    private static PageFile splitMarkdown(String slug, String fileName, String text, String hash) {
        var title = "";
        var intro = new ArrayList<String>();
        var blockTitles = new ArrayList<String>();
        var blockLines = new ArrayList<List<String>>();
        List<String> current = null;
        for (var line : text.split("\n", -1)) {
            var stripped = line.strip();
            if (stripped.startsWith("## ")) {
                blockTitles.add(stripped.substring(3).strip());
                current = new ArrayList<>();
                blockLines.add(current);
            } else if (stripped.startsWith("# ") && title.isEmpty() && current == null && intro.stream().allMatch(String::isEmpty)) {
                title = stripped.substring(2).strip();
            } else if (current == null) {
                intro.add(line);
            } else {
                current.add(line);
            }
        }
        var blocks = new ArrayList<String[]>();
        for (int i = 0; i < blockTitles.size(); i++) {
            blocks.add(new String[]{blockTitles.get(i), markdownToHtml(String.join("\n", blockLines.get(i)))});
        }
        return new PageFile(slug, fileName, title, markdownToHtml(String.join("\n", intro)), blocks, hash);
    }

    private static PageFile splitHtml(String slug, String fileName, String text, String hash) {
        var title = "";
        var first = H1_HTML.matcher(text);
        if (first.find() && !H2_HTML.matcher(text.substring(0, first.start())).find()) {
            title = plain(first.group(1));
            text = text.substring(0, first.start()) + text.substring(first.end());
        }
        var headings = H2_HTML.matcher(text);
        var blocks = new ArrayList<String[]>();
        String intro = null;
        int last = 0;
        String pendingTitle = null;
        while (headings.find()) {
            var chunk = text.substring(last, headings.start()).strip();
            if (pendingTitle == null) {
                intro = chunk;
            } else {
                blocks.add(new String[]{pendingTitle, chunk});
            }
            pendingTitle = plain(headings.group(1));
            last = headings.end();
        }
        var rest = text.substring(last).strip();
        if (pendingTitle == null) {
            intro = rest;
        } else {
            blocks.add(new String[]{pendingTitle, rest});
        }
        return new PageFile(slug, fileName, title, intro, blocks, hash);
    }

    /** Simple Markdown to HTML, the same as {@code markdown_to_html} in Django. */
    static String markdownToHtml(String text) {
        var out = new ArrayList<String>();
        var paragraph = new ArrayList<String>();
        var items = new ArrayList<String>();
        String listTag = null;
        for (var raw : text.split("\n", -1)) {
            var line = raw.strip();
            String bullet = line.startsWith("- ") || line.startsWith("* ") ? line.substring(2) : null;
            Matcher number = ORDERED.matcher(line);
            var isNumber = number.find();
            if (line.isEmpty()) {
                flushParagraph(out, paragraph);
                listTag = flushList(out, items, listTag);
            } else if (line.startsWith("### ") || line.startsWith("#### ")) {
                flushParagraph(out, paragraph);
                listTag = flushList(out, items, listTag);
                int level = line.startsWith("#### ") ? 4 : 3;
                out.add("<h%d>%s</h%d>".formatted(level, inline(line.substring(level + 1).strip()), level));
            } else if (bullet != null || isNumber) {
                flushParagraph(out, paragraph);
                var tag = bullet != null ? "ul" : "ol";
                if (listTag != null && !listTag.equals(tag)) {
                    listTag = flushList(out, items, listTag);
                }
                listTag = tag;
                items.add(bullet != null ? bullet : line.substring(number.end()));
            } else {
                listTag = flushList(out, items, listTag);
                paragraph.add(line);
            }
        }
        flushParagraph(out, paragraph);
        flushList(out, items, listTag);
        return String.join("\n", out);
    }

    private static void flushParagraph(List<String> out, List<String> paragraph) {
        if (!paragraph.isEmpty()) {
            out.add("<p>" + inline(String.join(" ", paragraph)) + "</p>");
            paragraph.clear();
        }
    }

    private static String flushList(List<String> out, List<String> items, String listTag) {
        if (!items.isEmpty()) {
            var body = new StringBuilder();
            items.forEach(item -> body.append("<li>").append(inline(item)).append("</li>"));
            out.add("<%s>%s</%s>".formatted(listTag, body, listTag));
            items.clear();
        }
        return null;
    }

    private static String inline(String text) {
        text = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        text = CODE.matcher(text).replaceAll("<code>$1</code>");
        text = BOLD.matcher(text).replaceAll("<strong>$1</strong>");
        text = ITALIC.matcher(text).replaceAll("<em>$1</em>");
        return LINK.matcher(text).replaceAll("<a href=\"$2\">$1</a>");
    }

    private static String plain(String fragment) {
        return Parser.unescapeEntities(TAG.matcher(fragment).replaceAll(""), false).strip();
    }

    private static String sha256(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
