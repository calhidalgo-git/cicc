package com.cicc.platform.learning.application.internal.eventhandlers;

import com.cicc.platform.learning.application.commandservices.LearningPathCommandService;
import com.cicc.platform.learning.domain.model.commands.SeedOfficialCoursesCommand;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Creates the official courses that are missing when the application starts. It replaces running
 * {@code manage.py load_courses} by hand after each deployment.
 */
@Service
@Slf4j
public class OfficialCoursesSeedingEventHandler {
    private final LearningPathCommandService learningPathCommandService;

    public OfficialCoursesSeedingEventHandler(LearningPathCommandService learningPathCommandService) {
        this.learningPathCommandService = learningPathCommandService;
    }

    @EventListener
    public void on(ApplicationReadyEvent event) {
        var summary = learningPathCommandService.handle(new SeedOfficialCoursesCommand());
        log.info("Official courses: {} paths and {} lessons created", summary.paths(), summary.lessons());
        summary.occupied().forEach(item ->
                log.warn("Official lesson not created because a lesson of your own uses its position: {}", item));
    }
}
