package com.cicc.platform.library.infrastructure.persistence.jpa.entities;

import com.cicc.platform.library.domain.model.valueobjects.ResourceArea;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Stores the area with its label (Mainframe, Distribuido, Transversal), the same values as Django.
 */
@Converter(autoApply = false)
public class ResourceAreaConverter implements AttributeConverter<ResourceArea, String> {
    @Override
    public String convertToDatabaseColumn(ResourceArea area) {
        return area == null ? null : area.label();
    }

    @Override
    public ResourceArea convertToEntityAttribute(String label) {
        return label == null ? null : ResourceArea.fromLabel(label);
    }
}
