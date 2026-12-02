package com.cicc.platform.learning.application.internal.outboundservices.acl;

import com.cicc.platform.content.interfaces.acl.ContentContextFacade;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Outbound service to the content context: which sections are topics of the knowledge of the area.
 */
@Service
public class ExternalContentService {
    private final ContentContextFacade contentContextFacade;

    public ExternalContentService(ContentContextFacade contentContextFacade) {
        this.contentContextFacade = contentContextFacade;
    }

    /**
     * @return the slugs of the sections that hang from the library
     */
    public Set<String> knowledgeTopics() {
        return contentContextFacade.knowledgeTopicSlugs();
    }
}
