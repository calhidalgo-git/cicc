package com.cicc.platform.audit.interfaces.acl;

import com.cicc.platform.audit.application.commandservices.AuditCommandService;
import com.cicc.platform.audit.domain.model.commands.RecordAuditCommand;
import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
import org.springframework.stereotype.Service;

/**
 * Audit context facade: other contexts record what a user did, like log(user, action) in Django.
 */
@Service
public class AuditContextFacade {
    private final AuditCommandService auditCommandService;
    private final IamContextFacade iamContextFacade;

    public AuditContextFacade(AuditCommandService auditCommandService, IamContextFacade iamContextFacade) {
        this.auditCommandService = auditCommandService;
        this.iamContextFacade = iamContextFacade;
    }

    /**
     * Records an action of a user.
     *
     * @param username the username, or null for an action without a user
     * @param action what happened
     */
    public void record(String username, String action) {
        Long userId = null;
        if (username != null) {
            var id = iamContextFacade.fetchUserIdByUsername(username);
            userId = id == null || id == 0L ? null : id;
        }
        auditCommandService.handle(new RecordAuditCommand(userId, action));
    }
}
