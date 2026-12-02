package com.cicc.platform.vault.infrastructure.crypto;

import com.cicc.platform.vault.application.internal.outboundservices.crypto.DataCipher.DataKeyException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Fernet compatible with cryptography.fernet, checked with the test vector of the specification
 * (https://github.com/fernet/spec, generate.json and verify.json).
 */
class FernetDataCipherTest {
    private static final String KEY = "cw_0x689RpI-jtRR7oE8h_eQsKImvJapLeSbXpwF4e4=";
    private static final String TOKEN = "gAAAAAAdwJ6wAAECAwQFBgcICQoLDA0ODy021cpGVWKZ_eEwCGM4BLLF_5CV9dOPmrhuVUPgJobwOz7JcbmrR64jVmpU4IwqDA==";
    private static final long TIMESTAMP = 499162800L;
    private static final byte[] IV = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15};

    @Test
    void newKeysAreValidAndDifferent() {
        var key = FernetDataCipher.newKey();
        assertThat(key).hasSize(44).endsWith("=").doesNotContain("+").doesNotContain("/");
        assertThat(FernetDataCipher.newKey()).isNotEqualTo(key);
        var cipher = new FernetDataCipher(key);
        var token = cipher.encrypt("dato".getBytes(StandardCharsets.UTF_8));
        assertThat(new String(cipher.decrypt(token), StandardCharsets.UTF_8)).isEqualTo("dato");
    }

    @Test
    void decryptsTheTokenOfTheSpecification() {
        var cipher = new FernetDataCipher(KEY);
        assertThat(new String(cipher.decrypt(TOKEN.getBytes(StandardCharsets.US_ASCII)), StandardCharsets.UTF_8)).isEqualTo("hello");
    }

    @Test
    void encryptsExactlyLikeTheSpecification() {
        var cipher = new FernetDataCipher(KEY);
        var token = cipher.encrypt("hello".getBytes(StandardCharsets.UTF_8), TIMESTAMP, IV);
        assertThat(new String(token, StandardCharsets.US_ASCII)).isEqualTo(TOKEN);
    }

    @Test
    void roundTripWithARandomIv() {
        var cipher = new FernetDataCipher(KEY);
        var token = cipher.encrypt("Clave-Ficticia-123".getBytes(StandardCharsets.UTF_8));
        assertThat(new String(cipher.decrypt(token), StandardCharsets.UTF_8)).isEqualTo("Clave-Ficticia-123");
    }

    @Test
    void aTamperedTokenIsRejected() {
        var cipher = new FernetDataCipher(KEY);
        var tampered = TOKEN.substring(0, 40) + (TOKEN.charAt(40) == 'A' ? 'B' : 'A') + TOKEN.substring(41);
        assertThatThrownBy(() -> cipher.decrypt(tampered.getBytes(StandardCharsets.US_ASCII))).isInstanceOf(DataKeyException.class);
    }

    @Test
    void anotherKeyCannotDecrypt() {
        var other = new FernetDataCipher("AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=");
        assertThatThrownBy(() -> other.decrypt(TOKEN.getBytes(StandardCharsets.US_ASCII)))
                .isInstanceOf(DataKeyException.class)
                .hasMessageContaining("not the one that encrypted it");
    }

    @Test
    void withoutKeyNothingCanBeRead() {
        var cipher = new FernetDataCipher("");
        assertThatThrownBy(() -> cipher.decrypt(TOKEN.getBytes(StandardCharsets.US_ASCII))).hasMessageContaining("CICC_DATA_KEY is missing");
        assertThatThrownBy(() -> new FernetDataCipher("corta").encrypt(new byte[]{1})).hasMessageContaining("not a valid Fernet key");
    }

    @Test
    void fingerprintIsTheHmacOfTheValueLikeDjango() {
        var cipher = new FernetDataCipher(KEY);
        assertThat(cipher.fingerprint("secreto")).hasSize(64).isEqualTo(cipher.fingerprint("secreto"));
        assertThat(cipher.fingerprint("secreto")).isNotEqualTo(cipher.fingerprint("otro"));
    }
}
