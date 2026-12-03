package com.cicc.platform.content.domain.repositories;

import com.cicc.platform.content.domain.model.aggregates.SectionPage;

import java.util.List;
import java.util.Optional;

public interface SectionPageRepository {
    Optional<SectionPage> findBySlug(String slug);

    List<SectionPage> findAll();

    boolean existsBySlug(String slug);

    SectionPage save(SectionPage page);
}
