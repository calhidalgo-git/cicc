package com.cicc.platform.content.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.content.infrastructure.persistence.jpa.entities.SectionPagePersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SectionPagePersistenceRepository extends JpaRepository<SectionPagePersistenceEntity, Long> {
    Optional<SectionPagePersistenceEntity> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<SectionPagePersistenceEntity> findAllByOrderByIdAsc();
}
