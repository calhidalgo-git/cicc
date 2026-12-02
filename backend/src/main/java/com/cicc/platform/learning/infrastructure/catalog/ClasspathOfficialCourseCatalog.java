package com.cicc.platform.learning.infrastructure.catalog;

import com.cicc.platform.learning.application.internal.outboundservices.catalog.OfficialCourseCatalog;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Reads the official courses from {@code classpath:content/courses/<slug>/}: a course.json with
 * the title, description, position, area and lessons, an intro.html and one HTML file per lesson.
 */
@Component
public class ClasspathOfficialCourseCatalog implements OfficialCourseCatalog {
    private static final String COURSES = "classpath:content/courses/*/course.json";

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    @Override
    public List<OfficialCourse> courses() {
        try {
            var courses = new ArrayList<OfficialCourse>();
            for (Resource definition : resolver.getResources(COURSES)) {
                courses.add(read(definition));
            }
            courses.sort(Comparator.comparingInt(OfficialCourse::position));
            return courses;
        } catch (IOException e) {
            throw new UncheckedIOException("Official courses could not be read", e);
        }
    }

    private OfficialCourse read(Resource definition) throws IOException {
        JsonNode json = jsonMapper.readTree(text(definition));
        var lessons = new ArrayList<OfficialLesson>();
        for (JsonNode item : json.get("lessons")) {
            lessons.add(new OfficialLesson(
                    item.get("position").asInt(),
                    item.get("title").asString(),
                    text(definition.createRelative(item.get("file").asString()))));
        }
        var legacyTitles = new ArrayList<String>();
        var legacy = json.get("legacy_resource_titles");
        if (legacy != null) {
            legacy.forEach(title -> legacyTitles.add(title.asString()));
        }
        return new OfficialCourse(
                json.get("slug").asString(),
                json.get("title").asString(),
                json.get("description").asString(),
                json.get("position").asInt(),
                json.get("area").asString(),
                text(definition.createRelative("intro.html")),
                List.copyOf(legacyTitles),
                List.copyOf(lessons),
                json.has("topic") ? json.get("topic").asString() : null);
    }

    private static String text(Resource resource) throws IOException {
        var content = resource.getContentAsString(StandardCharsets.UTF_8);
        // Some files are saved with the UTF-8 signature of Windows editors.
        return content.startsWith("\uFEFF") ? content.substring(1) : content;
    }
}
