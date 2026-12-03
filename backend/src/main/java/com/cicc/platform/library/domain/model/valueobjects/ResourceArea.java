package com.cicc.platform.library.domain.model.valueobjects;

/**
 * Area of a resource: the same three choices as Resource.area in Django.
 */
public enum ResourceArea {
    MAINFRAME("Mainframe"),
    DISTRIBUIDO("Distribuido"),
    TRANSVERSAL("Transversal");

    private final String label;

    ResourceArea(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /**
     * The area from its label, ignoring case.
     *
     * @throws IllegalArgumentException when it is not one of the three areas
     */
    public static ResourceArea fromLabel(String label) {
        for (var area : values()) {
            if (area.label.equalsIgnoreCase(label == null ? "" : label.strip())) {
                return area;
            }
        }
        throw new IllegalArgumentException("validation.resource.area.unknown");
    }
}
