package com.cicc.platform.learning.application.internal.outboundservices.catalog;

import java.util.List;

/**
 * Outbound port: the official courses shipped with the project (content/courses/ on the
 * classpath, the same files as hub/content/courses/ in Django).
 */
public interface OfficialCourseCatalog {
    /**
     * Official courses ordered by position.
     */
    List<OfficialCourse> courses();

    /**
     * An official course. {@code topic} is the topic of the library it belongs to, or null.
     */
    record OfficialCourse(String slug, String title, String description, int position, String area,
                          String introHtml, List<String> legacyResourceTitles, List<OfficialLesson> lessons, String topic) {
    }

    /**
     * An official lesson of a course.
     */
    record OfficialLesson(int position, String title, String bodyHtml) {
    }
}
