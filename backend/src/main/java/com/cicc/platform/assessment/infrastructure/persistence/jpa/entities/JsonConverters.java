package com.cicc.platform.assessment.infrastructure.persistence.jpa.entities;

import com.cicc.platform.assessment.domain.model.valueobjects.QuestionSnapshot;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

/**
 * JSON columns of the assessment context, like the JSONField of Django.
 */
public final class JsonConverters {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private JsonConverters() {
    }

    @Converter
    public static class StringList implements AttributeConverter<List<String>, String> {
        @Override
        public String convertToDatabaseColumn(List<String> value) {
            return JSON.writeValueAsString(value == null ? List.of() : value);
        }

        @Override
        public List<String> convertToEntityAttribute(String json) {
            return json == null || json.isBlank() ? List.of() : JSON.readValue(json, new TypeReference<List<String>>() { });
        }
    }

    @Converter
    public static class AnswerMap implements AttributeConverter<Map<String, Integer>, String> {
        @Override
        public String convertToDatabaseColumn(Map<String, Integer> value) {
            return JSON.writeValueAsString(value == null ? Map.of() : value);
        }

        @Override
        public Map<String, Integer> convertToEntityAttribute(String json) {
            return json == null || json.isBlank() ? Map.of() : JSON.readValue(json, new TypeReference<Map<String, Integer>>() { });
        }
    }

    @Converter
    public static class Snapshot implements AttributeConverter<List<QuestionSnapshot>, String> {
        @Override
        public String convertToDatabaseColumn(List<QuestionSnapshot> value) {
            return JSON.writeValueAsString(value == null ? List.of() : value);
        }

        @Override
        public List<QuestionSnapshot> convertToEntityAttribute(String json) {
            return json == null || json.isBlank() ? List.of() : JSON.readValue(json, new TypeReference<List<QuestionSnapshot>>() { });
        }
    }
}
