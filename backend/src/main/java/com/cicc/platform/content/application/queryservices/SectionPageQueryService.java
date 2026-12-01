package com.cicc.platform.content.application.queryservices;

import com.cicc.platform.content.domain.model.aggregates.SectionPage;
import com.cicc.platform.content.domain.model.queries.GetSectionPageBySlugQuery;
import com.cicc.platform.content.domain.model.queries.SearchSectionPagesQuery;

import java.util.List;
import java.util.Optional;

public interface SectionPageQueryService {
    Optional<SectionPage> handle(GetSectionPageBySlugQuery query);

    List<SectionPage> handle(SearchSectionPagesQuery query);
}
