package com.cicc.platform.vault.infrastructure.persistence.jpa.entities;

import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "secrets")
@Getter
@Setter
@NoArgsConstructor
public class SecretPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "fingerprint", nullable = false, unique = true, length = 64)
    private String fingerprint;

    /** The Fernet token, which is URL-safe base64 text. */
    @Column(name = "ciphertext", nullable = false)
    private String ciphertext;

    @Column(name = "context", nullable = false, length = 200)
    private String context;
}
