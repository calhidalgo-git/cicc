package com.cicc.platform.vault.application.internal.outboundservices.crypto;

/**
 * Outbound port: encryption of protected data with CICC_DATA_KEY, compatible with the Fernet
 * tokens the Django application stored.
 */
public interface DataCipher {
    byte[] encrypt(byte[] plaintext);

    /**
     * @throws DataKeyException when the key is missing or is not the one that encrypted the data
     */
    byte[] decrypt(byte[] token);

    /**
     * HMAC-SHA256 of the value with the key: identifies a repeated secret without storing it.
     */
    String fingerprint(String value);

    class DataKeyException extends RuntimeException {
        public DataKeyException(String message) {
            super(message);
        }
    }
}
