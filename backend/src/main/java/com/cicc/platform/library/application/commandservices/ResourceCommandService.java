package com.cicc.platform.library.application.commandservices;

import com.cicc.platform.library.domain.model.aggregates.Resource;
import com.cicc.platform.library.domain.model.aggregates.ResourceVersion;
import com.cicc.platform.library.domain.model.commands.AddResourceVersionCommand;
import com.cicc.platform.library.domain.model.commands.CreateResourceCommand;
import com.cicc.platform.library.domain.model.commands.UpdateResourceCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;

public interface ResourceCommandService {
    Result<Resource, ApplicationError> handle(CreateResourceCommand command);

    Result<Resource, ApplicationError> handle(UpdateResourceCommand command);

    Result<ResourceVersion, ApplicationError> handle(AddResourceVersionCommand command);
}
