package com.cicc.platform.learning.application.internal.outboundservices.acl;

import com.cicc.platform.vault.application.VaultService;
import org.springframework.stereotype.Service;

/**
 * Outbound service to the vault context: the passwords and images of the imported documentation
 * are stored encrypted there.
 */
@Service
public class ExternalVaultService {
    /** Mark left in the lesson in place of a password, the same as in Django. */
    public static final String SECRET_TOKEN = "⟦secreto:%d⟧";

    private final VaultService vaultService;

    public ExternalVaultService(VaultService vaultService) {
        this.vaultService = vaultService;
    }

    /**
     * Encrypts a password and returns the mark to leave in the text.
     *
     * @param value the password
     * @param context where it was found
     * @return the mark and whether the secret is new
     */
    public Stored protectSecret(String value, String context) {
        var stored = vaultService.protectTracked(value, context);
        return new Stored(SECRET_TOKEN.formatted(stored.item().getId()), stored.created());
    }

    /**
     * Encrypts an image and returns its key, the SHA-256 of the content.
     *
     * @param content the bytes of the image
     * @param contentType its media type
     * @return the key and whether the image is new
     */
    public Stored storeImage(byte[] content, String contentType) {
        var stored = vaultService.storeAssetTracked(content, contentType);
        return new Stored(stored.item().getKey(), stored.created());
    }

    /**
     * A reference to stored protected content and whether this call created it.
     */
    public record Stored(String reference, boolean created) {
    }
}
