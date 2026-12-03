package com.cicc.platform.learning.domain.model.valueobjects;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Manifest of the documentation of the area that becomes learning paths (courses).
 * <p>
 *     It lives outside the repository, next to it ({@code ../contenido-bn/manifest.json}), with the
 *     same format as {@code import_docs} in Django. See {@code memoria/IMPORTAR-DOCUMENTACION.md}.
 * </p>
 *
 * @param source folder with the Markdown documents; may be replaced from the command line
 * @param exclude files, relative to the source, that are never imported
 * @param protect exact values that are always encrypted, for passwords without a label
 * @param courses the courses, each with a unique slug
 */
public record DocsManifest(String source, List<String> exclude, List<String> protect, List<Course> courses) {
    public static final Set<String> AREAS = Set.of("Mainframe", "Distribuido", "Transversal");

    public DocsManifest {
        exclude = exclude == null ? List.of() : List.copyOf(exclude);
        protect = protect == null ? List.of() : protect.stream().filter(value -> value != null && !value.isEmpty()).toList();
        courses = courses == null ? List.of() : List.copyOf(courses);
        if (courses.isEmpty()) {
            throw new IllegalArgumentException("El manifiesto necesita cursos con «slug» único.");
        }
        var slugs = new HashSet<String>();
        for (var course : courses) {
            if (course.slug() == null || course.slug().isBlank() || !slugs.add(course.slug())) {
                throw new IllegalArgumentException("El manifiesto necesita cursos con «slug» único.");
            }
        }
    }

    /**
     * One course of the manifest.
     *
     * @param slug unique identifier in the address of the path
     * @param position order in the catalog (100 when missing)
     * @param area Mainframe, Distribuido or Transversal (Transversal when missing)
     * @param title title of the path
     * @param description text of the catalog
     * @param intro introduction in Markdown
     * @param items files or folders, relative to the source, in order
     * @param topic the topic of the library it belongs to (mainframe, distributed, ...), or null
     */
    public record Course(String slug, Integer position, String area, String title, String description,
                         String intro, List<String> items, String topic) {
        public Course {
            position = position == null ? 100 : position;
            area = area == null || area.isBlank() ? "Transversal" : area;
            description = description == null ? "" : description;
            intro = intro == null ? "" : intro;
            items = items == null ? List.of() : List.copyOf(items);
            topic = topic == null || topic.isBlank() ? null : topic.strip();
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("%s: falta «title».".formatted(slug));
            }
            if (!AREAS.contains(area)) {
                throw new IllegalArgumentException("%s: el área debe ser Mainframe, Distribuido o Transversal.".formatted(slug));
            }
        }
    }
}
