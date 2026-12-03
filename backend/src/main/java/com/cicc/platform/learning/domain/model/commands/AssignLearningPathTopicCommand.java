package com.cicc.platform.learning.domain.model.commands;

import java.util.regex.Pattern;

/**
 * Command to place a learning path in a topic of the knowledge of the area, inside the library.
 *
 * @param learningPathId the path
 * @param topic the slug of the topic (a section that hangs from the library), or null to take it out
 */
public record AssignLearningPathTopicCommand(Long learningPathId, String topic) {
    private static final Pattern SLUG = Pattern.compile("^[a-z0-9-]{1,50}$");

    public AssignLearningPathTopicCommand {
        if (learningPathId == null || learningPathId <= 0) {
            throw new IllegalArgumentException("validation.learning-path.id.positive");
        }
        topic = topic == null || topic.isBlank() ? null : topic.strip();
        if (topic != null && !SLUG.matcher(topic).matches()) {
            throw new IllegalArgumentException("validation.learning-path.topic.format");
        }
    }
}
