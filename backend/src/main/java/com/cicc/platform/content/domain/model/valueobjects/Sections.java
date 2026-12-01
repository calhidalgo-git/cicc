package com.cicc.platform.content.domain.model.valueobjects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The menu of CICC: NAV and GATES of hub/permissions.py, in the same order. The Django gates on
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
        items.add(section("dashboard", "Vista general", "◈"));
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
            items.add(section(module[0], module[1], "▤"));
        }
        items.add(section("components", "Mapa de componentes", "⌘"));
        items.add(section("search", "Búsqueda global", "⌕"));
        items.add(section("library", "Biblioteca", "▤"));
        items.add(section("videos", "Videoteca", "▷"));
        items.add(section("links", "Enlaces útiles", "↗"));
        items.add(section("paths", "Rutas de aprendizaje", "⌘"));
        items.add(section("lessons", "Mis lecciones", "▧"));
        items.add(section("assessments", "Evaluaciones", "◇"));
        items.add(section("results", "Mis resultados", "✓"));
        items.add(section("questions", "Banco de preguntas", "⊞"));
        items.add(section("reports", "Reportes", "▥"));
        items.add(section("users", "Usuarios", "♧"));
        items.add(section("roles", "Roles y permisos", "⚿"));
        items.add(section("settings", "Configuración", "⚙"));
        items.add(section("audit", "Auditoría", "≡"));
        items.add(section("backups", "Respaldos", "↺"));
        ALL = List.copyOf(items);
    }

    private Sections() {
    }

    private static Section section(String slug, String label, String icon) {
        return new Section(slug, label, icon, GATES.get(slug));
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
