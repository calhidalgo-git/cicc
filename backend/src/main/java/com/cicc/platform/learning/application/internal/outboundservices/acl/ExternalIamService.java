package com.cicc.platform.learning.application.internal.outboundservices.acl;

import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
import com.cicc.platform.learning.domain.model.valueobjects.UserId;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Anti-corruption layer to the iam context: turns a username into the user id the learning
 * context stores.
 */
@Service
public class ExternalIamService {
    private final IamContextFacade iamContextFacade;

    public ExternalIamService(IamContextFacade iamContextFacade) {
        this.iamContextFacade = iamContextFacade;
    }

    public Optional<UserId> fetchUserIdByUsername(String username) {
        var id = iamContextFacade.fetchUserIdByUsername(username);
        return id == null || id == 0L ? Optional.empty() : Optional.of(new UserId(id));
    }
}
