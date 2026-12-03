package com.cicc.platform.content.domain.model.valueobjects;

/**
 * An entry of the menu.
 *
 * @param slug the stable key, also the key of its theory page
 * @param label the name shown in the menu
 * @param icon the symbol shown next to it
 * @param requiredPermission the permission needed to open it, or null when every user can
 * @param group the block of the menu: start, learn, evaluate or manage
 * @param parent the slug of the entry it hangs from, or null for a top-level entry
 */
public record Section(String slug, String label, String icon, String requiredPermission, String group, String parent) {
    public boolean isOpenTo(java.util.Collection<String> authorities) {
        return requiredPermission == null || authorities.contains(requiredPermission);
    }
}
