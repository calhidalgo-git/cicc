package com.cicc.platform.audit.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.audit.infrastructure.persistence.jpa.entities.AuditRecordPersistenceEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditRecordPersistenceRepository extends JpaRepository<AuditRecordPersistenceEntity, Long> {
    List<AuditRecordPersistenceEntity> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);
}
