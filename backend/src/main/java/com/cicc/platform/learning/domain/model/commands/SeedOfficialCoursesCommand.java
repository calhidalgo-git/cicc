package com.cicc.platform.learning.domain.model.commands;

/**
 * Seed official courses command: creates the official courses and lessons that are missing.
 * It never rewrites what already exists, like load_courses without --force in Django.
 */
public record SeedOfficialCoursesCommand() {
}
