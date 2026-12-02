package com.cicc.platform.vault.application;

import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import com.cicc.platform.shared.application.storage.FileStorageService;
import com.cicc.platform.vault.application.internal.outboundservices.crypto.DataCipher;
import com.cicc.platform.vault.domain.model.aggregates.PrivateAsset;
import com.cicc.platform.vault.domain.model.aggregates.Secret;
import com.cicc.platform.vault.domain.repositories.PrivateAssetRepository;
import com.cicc.platform.vault.domain.repositories.SecretRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Protected data: storing and revealing secrets, and storing and reading encrypted assets.
 */
@Service
public class VaultService {
    private final SecretRepository secretRepository;
    private final PrivateAssetRepository privateAssetRepository;
    private final DataCipher dataCipher;
    private final FileStorageService fileStorageService;

    public VaultService(SecretRepository secretRepository, PrivateAssetRepository privateAssetRepository,
                        DataCipher dataCipher, FileStorageService fileStorageService) {
        this.secretRepository = secretRepository;
        this.privateAssetRepository = privateAssetRepository;
        this.dataCipher = dataCipher;
        this.fileStorageService = fileStorageService;
    }

    /**
     * Stores a secret encrypted, or returns the one that already has the same value.
     */
    public Secret protect(String value, String context) {
        var fingerprint = dataCipher.fingerprint(value);
        return secretRepository.findByFingerprint(fingerprint).orElseGet(() -> secretRepository.save(new Secret(
                fingerprint, new String(dataCipher.encrypt(value.getBytes(StandardCharsets.UTF_8)), StandardCharsets.US_ASCII), context)));
    }

    /**
     * Same as {@link #protect(String, String)}, and says whether the secret is new.
     */
    public Stored<Secret> protectTracked(String value, String context) {
        var existing = secretRepository.findByFingerprint(dataCipher.fingerprint(value));
        return existing.map(secret -> new Stored<>(secret, false))
                .orElseGet(() -> new Stored<>(protect(value, context), true));
    }

    /**
     * The secret and its decrypted value.
     */
    public Result<RevealedSecret, ApplicationError> reveal(Long secretId) {
        var secret = secretRepository.findById(secretId);
        if (secret.isEmpty()) {
            return Result.failure(ApplicationError.notFound("Secret", secretId.toString()));
        }
        try {
            var value = new String(dataCipher.decrypt(secret.get().getCiphertext().getBytes(StandardCharsets.US_ASCII)), StandardCharsets.UTF_8);
            return Result.success(new RevealedSecret(secret.get(), value));
        } catch (DataCipher.DataKeyException e) {
            return Result.failure(ApplicationError.unexpected("reveal-secret", e.getMessage()));
        }
    }

    /**
     * Stores an asset encrypted on disk, once per content.
     */
    public PrivateAsset storeAsset(byte[] content, String contentType) {
        var key = sha256(content);
        return privateAssetRepository.findByKey(key).orElseGet(() -> {
            var path = fileStorageService.store("assets", key, dataCipher.encrypt(content));
            return privateAssetRepository.save(new PrivateAsset(key, contentType, path, content.length));
        });
    }

    /**
     * Same as {@link #storeAsset(byte[], String)}, and says whether the asset is new.
     */
    public Stored<PrivateAsset> storeAssetTracked(byte[] content, String contentType) {
        var existing = privateAssetRepository.findByKey(sha256(content));
        return existing.map(asset -> new Stored<>(asset, false))
                .orElseGet(() -> new Stored<>(storeAsset(content, contentType), true));
    }

    /**
     * The decrypted bytes of an asset.
     */
    public Result<AssetContent, ApplicationError> readAsset(String key) {
        var asset = privateAssetRepository.findByKey(key);
        if (asset.isEmpty()) {
            return Result.failure(ApplicationError.notFound("PrivateAsset", key));
        }
        var encrypted = fileStorageService.read(asset.get().getFilePath());
        if (encrypted.isEmpty()) {
            return Result.failure(ApplicationError.notFound("PrivateAsset", key));
        }
        try {
            return Result.success(new AssetContent(asset.get().getContentType(), dataCipher.decrypt(encrypted.get())));
        } catch (DataCipher.DataKeyException e) {
            return Result.failure(ApplicationError.unexpected("read-asset", e.getMessage()));
        }
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public record RevealedSecret(Secret secret, String value) {
    }

    public record AssetContent(String contentType, byte[] bytes) {
    }

    /**
     * A stored item and whether this call created it.
     */
    public record Stored<T>(T item, boolean created) {
    }
}
