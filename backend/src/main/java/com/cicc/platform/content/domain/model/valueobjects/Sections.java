package com.cicc.platform.content.domain.model.valueobjects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The menu of CICC: the 26 entries of NAV and the GATES of hub/permissions.py. The knowledge of the
 * area and the map of components hang from the library, so they come right after it. The Django gates on
 * users, groups and settings (auth.view_user, auth.view_group, auth.change_group) become
 * manage_users, the permission of the administrator in the new API.
 */
public final class Sections {
    private static final Map<String, String> GATES = Map.of(
            "questions", "change_question",
            "reports", "view_reports",
            "users", "manage_users",
            "roles", "manage_users",
            "settings", "manage_users",
            "audit", "view_audit",
            "backups", "export_backup");

    private static final List<Section> ALL;

    static {
        var items = new ArrayList<Section>();
        items.add(section("dashboard", "Vista general", "◈", "start", null));
        items.add(section("search", "Búsqueda global", "⌕", "start", null));
        items.add(section("library", "Biblioteca", "▤", "learn", null));
        // The knowledge of the area hangs from the library (decided by Rafael on 2-12-2026).
        for (var module : new String[][]{
                {"knowledge", "Conocimiento del área"},
                {"environment", "Ambiente de certificación"},
                {"mainframe", "Mainframe"},
                {"distributed", "Distribuido"},
                {"lifecycle", "Ciclo de vida y pruebas"},
                {"tools", "Herramientas QA / ClearQuest"},
                {"procedures", "Procedimientos de certificación"},
                {"incidents", "Incidentes y soluciones"},
                {"glossary", "Glosario"}}) {
            items.add(section(module[0], module[1], "▤", "learn", "library"));
        }
        items.add(section("components", "Mapa de componentes", "⌘", "learn", "library"));
        items.add(section("videos", "Videoteca", "▷", "learn", null));
        items.add(section("links", "Enlaces útiles", "↗", "learn", null));
        items.add(section("paths", "Rutas de aprendizaje", "⌘", "learn", null));
        items.add(section("lessons", "Mis lecciones", "▧", "learn", null));
        items.add(section("assessments", "Evaluaciones", "◇", "evaluate", null));
        items.add(section("results", "Mis resultados", "✓", "evaluate", null));
        items.add(section("questions", "Banco de preguntas", "⊞", "evaluate", null));
        items.add(section("reports", "Reportes", "▥", "manage", null));
        items.add(section("users", "Usuarios", "♧", "manage", null));
        items.add(section("roles", "Roles y permisos", "⚿", "manage", null));
        items.add(section("settings", "Configuración", "⚙", "manage", null));
        items.add(section("audit", "Auditoría", "≡", "manage", null));
        items.add(section("backups", "Respaldos", "↺", "manage", null));
        ALL = List.copyOf(items);
    }

    private Sections() {
    }

    private static Section section(String slug, String label, String icon, String group, String parent) {
        return new Section(slug, label, icon, GATES.get(slug), group, parent);
    }

    public static List<Section> all() {
        return ALL;
    }

    public static Optional<Section> bySlug(String slug) {
        return ALL.stream().filter(section -> section.slug().equals(slug)).findFirst();
    }

    /**
     * Sections a user with these authorities can open, in menu order.
     */
    public static List<Section> visibleTo(java.util.Collection<String> authorities) {
        return ALL.stream().filter(section -> section.isOpenTo(authorities)).toList();
    }
}
