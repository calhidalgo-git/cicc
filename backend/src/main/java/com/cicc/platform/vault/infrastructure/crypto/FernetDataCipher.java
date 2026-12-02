package com.cicc.platform.vault.infrastructure.crypto;

import com.cicc.platform.vault.application.internal.outboundservices.crypto.DataCipher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Fernet (https://github.com/fernet/spec) with the JDK only: AES-128-CBC with PKCS7 padding and
 * HMAC-SHA256, URL-safe base64. It reads and writes the same tokens as cryptography.fernet in
 * Python, so the data encrypted by Django keeps working with the same CICC_DATA_KEY.
 */
@Service
public class FernetDataCipher implements DataCipher {
    private static final byte VERSION = (byte) 0x80;
    private static final int HEADER = 1 + 8 + 16;
    private static final int HMAC_LENGTH = 32;

    private final String key;
    private final SecureRandom random = new SecureRandom();

    /**
     * A new key, like {@code Fernet.generate_key()} in Python and {@code generate_data_key} in
     * Django: 32 random bytes (16 to sign and 16 to encrypt) in URL-safe base64.
     *
     * @return the key, ready for CICC_DATA_KEY
     */
    public static String newKey() {
        var key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getUrlEncoder().encodeToString(key);
    }

    public FernetDataCipher(@Value("${cicc.data-key:}") String key) {
        this.key = key == null ? "" : key.strip();
    }

    @Override
    public byte[] encrypt(byte[] plaintext) {
        return encrypt(plaintext, Instant.now().getEpochSecond(), randomIv());
    }

    byte[] encrypt(byte[] plaintext, long timestamp, byte[] iv) {
        var keys = keys();
        try {
            var cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(keys[1], "AES"), new IvParameterSpec(iv));
            var ciphertext = cipher.doFinal(plaintext);
            var body = ByteBuffer.allocate(HEADER + ciphertext.length)
                    .put(VERSION).putLong(timestamp).put(iv).put(ciphertext).array();
            var token = ByteBuffer.allocate(body.length + HMAC_LENGTH).put(body).put(hmac(keys[0], body)).array();
            return Base64.getUrlEncoder().encode(token);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Fernet encryption failed", e);
        }
    }

    @Override
    public byte[] decrypt(byte[] token) {
        var keys = keys();
        byte[] data;
        try {
            data = Base64.getUrlDecoder().decode(new String(token, StandardCharsets.US_ASCII).strip());
        } catch (IllegalArgumentException e) {
            throw invalidToken();
        }
        if (data.length < HEADER + HMAC_LENGTH || data[0] != VERSION) {
            throw invalidToken();
        }
        var body = Arrays.copyOfRange(data, 0, data.length - HMAC_LENGTH);
        var signature = Arrays.copyOfRange(data, data.length - HMAC_LENGTH, data.length);
        if (!MessageDigest.isEqual(signature, hmac(keys[0], body))) {
            throw invalidToken();
        }
        var iv = Arrays.copyOfRange(body, 9, HEADER);
        var ciphertext = Arrays.copyOfRange(body, HEADER, body.length);
        try {
            var cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(keys[1], "AES"), new IvParameterSpec(iv));
            return cipher.doFinal(ciphertext);
        } catch (GeneralSecurityException e) {
            throw invalidToken();
        }
    }

    @Override
    public String fingerprint(String value) {
        if (key.isEmpty()) {
            throw missingKey();
        }
        return HexFormat.of().formatHex(hmac(key.getBytes(StandardCharsets.US_ASCII), value.getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * @return {signing key, encryption key}
     */
    private byte[][] keys() {
        if (key.isEmpty()) {
            throw missingKey();
        }
        byte[] raw;
        try {
            raw = Base64.getUrlDecoder().decode(key);
        } catch (IllegalArgumentException e) {
            throw new DataKeyException("CICC_DATA_KEY is not a valid Fernet key");
        }
        if (raw.length != 32) {
            throw new DataKeyException("CICC_DATA_KEY is not a valid Fernet key");
        }
        return new byte[][]{Arrays.copyOfRange(raw, 0, 16), Arrays.copyOfRange(raw, 16, 32)};
    }

    private static byte[] hmac(byte[] signingKey, byte[] data) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingKey, "HmacSHA256"));
            return mac.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC failed", e);
        }
    }

    private byte[] randomIv() {
        var iv = new byte[16];
        random.nextBytes(iv);
        return iv;
    }

    private static DataKeyException missingKey() {
        return new DataKeyException("CICC_DATA_KEY is missing: the protected data cannot be read");
    }

    private static DataKeyException invalidToken() {
        return new DataKeyException("The data could not be decrypted: the current CICC_DATA_KEY is not the one that encrypted it");
    }
}
