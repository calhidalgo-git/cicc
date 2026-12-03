package com.cicc.platform.iam.infrastructure.persistence.jpa.repositories;

import com.cicc.platform.iam.infrastructure.persistence.jpa.entities.LoginFailurePersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Spring Data repository for the failed sign-ins.
 */
@Repository
public interface LoginFailurePersistenceRepository extends JpaRepository<LoginFailurePersistenceEntity, Long> {
    Optional<LoginFailurePersistenceEntity> findByUsernameAndClientAddress(String username, String clientAddress);

    @Transactional
    @Modifying
    @Query("DELETE FROM LoginFailurePersistenceEntity f WHERE f.username = :username AND f.clientAddress = :clientAddress")
    void deleteByUsernameAndClientAddress(@Param("username") String username, @Param("clientAddress") String clientAddress);

    @Transactional
    @Modifying
    @Query("DELETE FROM LoginFailurePersistenceEntity f WHERE f.username = :username")
    void deleteByUsername(@Param("username") String username);
}
