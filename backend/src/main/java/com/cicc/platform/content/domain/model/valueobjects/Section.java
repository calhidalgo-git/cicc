package com.cicc.platform.content.domain.model.valueobjects;

/**
 * An entry of the menu.
 *
 * @param slug the stable key, also the key of its theory page
 * @param label the name shown in the menu
 * @param icon the symbol shown next to it
 * @param requiredPermission the permission needed to open it, or null when every user can
 */
public record Section(String slug, String label, String icon, String requiredPermission) {
    public boolean isOpenTo(java.util.Collection<String> authorities) {
        return requiredPermission == null || authorities.contains(requiredPermission);
    }
}
