package com.cicc.platform.library.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.library.infrastructure.persistence.jpa.entities.ResourceVersionPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResourceVersionPersistenceRepository extends JpaRepository<ResourceVersionPersistenceEntity, Long> {
    List<ResourceVersionPersistenceEntity> findByResourceIdOrderByNumberAsc(Long resourceId);

    boolean existsByResourceIdAndNumber(Long resourceId, int number);

    @Query("select coalesce(max(v.number), 0) from ResourceVersionPersistenceEntity v where v.resourceId = :resourceId")
    int findMaxNumberByResourceId(@Param("resourceId") Long resourceId);

    @Query("select v.resourceId, count(v) from ResourceVersionPersistenceEntity v where v.resourceId in :resourceIds group by v.resourceId")
    List<Object[]> countByResourceIds(@Param("resourceIds") List<Long> resourceIds);
}
