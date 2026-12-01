package com.cicc.platform.iam.domain.model.valueobjects;

/**
 * Permissions
 * <p>
 *     Fine-grained permissions of CICC. The codes are the same codenames used by the Django
 *     application ({@code hub.view_reports}, {@code hub.change_lesson}, ...) so both systems
 *     can be compared while the migration lasts.
 * </p>
 */
public enum Permissions {
    VIEW_RESOURCE("view_resource"),
    ADD_RESOURCE("add_resource"),
    CHANGE_RESOURCE("change_resource"),
    VIEW_RESOURCE_VERSION("view_resourceversion"),
    ADD_RESOURCE_VERSION("add_resourceversion"),
    CHANGE_RESOURCE_VERSION("change_resourceversion"),
    VIEW_LEARNING_PATH("view_learningpath"),
    ADD_LEARNING_PATH("add_learningpath"),
    CHANGE_LEARNING_PATH("change_learningpath"),
    VIEW_LESSON("view_lesson"),
    ADD_LESSON("add_lesson"),
    CHANGE_LESSON("change_lesson"),
    VIEW_SECTION_PAGE("view_sectionpage"),
    CHANGE_SECTION_PAGE("change_sectionpage"),
    VIEW_QUESTION("view_question"),
    ADD_QUESTION("add_question"),
    CHANGE_QUESTION("change_question"),
    VIEW_ASSESSMENT("view_assessment"),
    ADD_ASSESSMENT("add_assessment"),
    CHANGE_ASSESSMENT("change_assessment"),
    VIEW_SECRET("view_secret"),
    VIEW_AUDIT("view_audit"),
    VIEW_REPORTS("view_reports"),
    EXPORT_BACKUP("export_backup"),
    MANAGE_USERS("manage_users");

    private final String code;

    Permissions(String code) {
        this.code = code;
    }

    /**
     * Get the permission code used as a Spring Security authority.
     *
     * @return the permission code, for example {@code view_reports}
     */
    public String code() {
        return code;
    }
}
