package com.cicc.platform.vault.domain.model.aggregates;

import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

import java.util.Date;

/**
 * Secret aggregate root: a password or key taken out of imported content and stored encrypted.
 * <p>
 *     The lesson text only keeps the mark {@code ⟦secreto:<id>⟧}. The value is decrypted when a
 *     user with {@code view_secret} asks for it, and each reveal is audited.
 * </p>
 */
@Getter
public class Secret extends AbstractDomainAggregateRoot<Secret> {
    private Long id;
    private String fingerprint;
    private String ciphertext;
    private String context;
    private Date createdAt;

    protected Secret() {
    }

    public Secret(String fingerprint, String ciphertext, String context) {
        this.fingerprint = fingerprint;
        this.ciphertext = ciphertext;
        this.context = context == null ? "" : (context.length() > 200 ? context.substring(0, 200) : context);
    }

    public static Secret reconstitute(Long id, String fingerprint, String ciphertext, String context, Date createdAt) {
        var secret = new Secret(fingerprint, ciphertext, context);
        secret.id = id;
        secret.createdAt = createdAt;
        return secret;
    }
}
