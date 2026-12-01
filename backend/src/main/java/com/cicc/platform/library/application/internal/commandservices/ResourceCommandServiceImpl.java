package com.cicc.platform.library.application.internal.commandservices;

import com.cicc.platform.learning.interfaces.acl.LearningContextFacade;
import com.cicc.platform.library.application.commandservices.ResourceCommandService;
import com.cicc.platform.library.domain.model.aggregates.Resource;
import com.cicc.platform.library.domain.model.aggregates.ResourceVersion;
import com.cicc.platform.library.domain.model.commands.AddResourceVersionCommand;
import com.cicc.platform.library.domain.model.commands.CreateResourceCommand;
import com.cicc.platform.library.domain.model.commands.UpdateResourceCommand;
import com.cicc.platform.library.domain.repositories.ResourceRepository;
import com.cicc.platform.library.domain.repositories.ResourceVersionRepository;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import com.cicc.platform.shared.application.storage.FileStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
@Slf4j
public class ResourceCommandServiceImpl implements ResourceCommandService {
    private final ResourceRepository resourceRepository;
    private final ResourceVersionRepository resourceVersionRepository;
    private final FileStorageService fileStorageService;
    private final LearningContextFacade learningContextFacade;

    public ResourceCommandServiceImpl(ResourceRepository resourceRepository,
                                      ResourceVersionRepository resourceVersionRepository,
                                      FileStorageService fileStorageService,
                                      LearningContextFacade learningContextFacade) {
        this.resourceRepository = resourceRepository;
        this.resourceVersionRepository = resourceVersionRepository;
        this.fileStorageService = fileStorageService;
        this.learningContextFacade = learningContextFacade;
    }

    @Override
    public Result<Resource, ApplicationError> handle(CreateResourceCommand command) {
        if (command.learningPathId() != null && learningContextFacade.fetchLearningPathSummary(command.learningPathId()).isEmpty()) {
            return Result.failure(ApplicationError.notFound("LearningPath", command.learningPathId().toString()));
        }
        try {
            return Result.success(resourceRepository.save(new Resource(command)));
        } catch (RuntimeException e) {
            log.error("Could not create resource {}: {}", command.title(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("create-resource", "The resource could not be saved"));
        }
    }

    @Override
    public Result<Resource, ApplicationError> handle(UpdateResourceCommand command) {
        var existing = resourceRepository.findById(command.resourceId());
        if (existing.isEmpty()) {
            return Result.failure(ApplicationError.notFound("Resource", command.resourceId().toString()));
        }
        if (command.learningPathId() != null && learningContextFacade.fetchLearningPathSummary(command.learningPathId()).isEmpty()) {
            return Result.failure(ApplicationError.notFound("LearningPath", command.learningPathId().toString()));
        }
        try {
            return Result.success(resourceRepository.save(existing.get().update(command)));
        } catch (RuntimeException e) {
            log.error("Could not update resource {}: {}", command.resourceId(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("update-resource", "The resource could not be saved"));
        }
    }

    @Override
    public Result<ResourceVersion, ApplicationError> handle(AddResourceVersionCommand command) {
        if (resourceRepository.findById(command.resourceId()).isEmpty()) {
            return Result.failure(ApplicationError.notFound("Resource", command.resourceId().toString()));
        }
        int number = command.number() != null
                ? command.number()
                : resourceVersionRepository.findMaxNumberByResourceId(command.resourceId()) + 1;
        if (resourceVersionRepository.existsByResourceIdAndNumber(command.resourceId(), number)) {
            return Result.failure(ApplicationError.conflict("ResourceVersion", "Version %d already exists".formatted(number)));
        }
        try {
            String path = null;
            String name = null;
            String type = null;
            if (command.hasFile()) {
                var today = LocalDate.now();
                var folder = "resources/%d/%02d".formatted(today.getYear(), today.getMonthValue());
                path = fileStorageService.store(folder, command.fileName(), command.content());
                name = command.fileName() == null || command.fileName().isBlank() ? "archivo" : command.fileName();
                type = command.contentType();
            }
            var version = new ResourceVersion(command.resourceId(), number, command.notes(), path, name, type);
            return Result.success(resourceVersionRepository.save(version));
        } catch (RuntimeException e) {
            log.error("Could not add version to resource {}: {}", command.resourceId(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("add-resource-version", "The version could not be saved"));
        }
    }
}
