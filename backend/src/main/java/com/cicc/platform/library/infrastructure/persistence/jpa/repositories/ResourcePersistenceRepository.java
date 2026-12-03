package com.cicc.platform.library.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.library.infrastructure.persistence.jpa.entities.ResourcePersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResourcePersistenceRepository extends JpaRepository<ResourcePersistenceEntity, Long> {
    /**
     * Same filters as resource_list in Django: text in title, description or area (case
     * insensitive), exact area and exact kind.
     */
    @Query("""
            select r from ResourcePersistenceEntity r
            where (:includeUnpublished = true or r.published = true)
              and (:text is null
                   or lower(r.title) like lower(concat('%', :text, '%'))
                   or lower(r.description) like lower(concat('%', :text, '%'))
                   or lower(cast(r.area as string)) like lower(concat('%', :text, '%')))
              and (:area is null or cast(r.area as string) = :area)
              and (:kind is null or r.kind = :kind)
            order by r.id
            """)
    List<ResourcePersistenceEntity> search(@Param("text") String text,
                                           @Param("area") String area,
                                           @Param("kind") String kind,
                                           @Param("includeUnpublished") boolean includeUnpublished);
}
