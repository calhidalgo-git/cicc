package com.cicc.platform.iam.infrastructure.hashing.bcrypt.services;

import com.cicc.platform.iam.infrastructure.hashing.bcrypt.BCryptHashingService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * This class implements the {@link BCryptHashingService} interface.
 * It is used to hash passwords using the BCrypt algorithm.
 * <p>
 *     It also checks the passwords migrated from Django ({@code pbkdf2_sha256$<iterations>$<salt>$<hash>}),
 *     so people keep their password after the data migration (phase 5). Those passwords are saved
 *     again with BCrypt the first time the person signs in ({@link #upgradeEncoding(String)}).
 * </p>
 */
@Service
public class HashingServiceImpl implements BCryptHashingService {
    private static final String DJANGO_PREFIX = "pbkdf2_sha256$";

    private final BCryptPasswordEncoder passwordEncoder;

    HashingServiceImpl() {
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    /**
     * Hash a password using the BCrypt algorithm
     * @param rawPassword the password to hash
     * @return String the hashed password
     */
    @Override
    public String encode(CharSequence rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    /**
     * Check if a raw password matches a hashed password, in BCrypt or in the format of Django.
     * @param rawPassword the raw password
     * @param encodedPassword the hashed password
     * @return boolean true if the raw password matches the hashed password, false otherwise
     */
    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (encodedPassword != null && encodedPassword.startsWith(DJANGO_PREFIX)) {
            return matchesDjango(rawPassword, encodedPassword);
        }
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }

    /**
     * A password migrated from Django is saved again with BCrypt.
     *
     * @param encodedPassword the stored password
     * @return true for the format of Django
     */
    @Override
    public boolean upgradeEncoding(String encodedPassword) {
        return encodedPassword != null && encodedPassword.startsWith(DJANGO_PREFIX);
    }

    private static boolean matchesDjango(CharSequence rawPassword, String encodedPassword) {
        var parts = encodedPassword.split("\\$", 4);
        if (parts.length != 4 || rawPassword == null) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            var expected = Base64.getDecoder().decode(parts[3]);
            var spec = new PBEKeySpec(rawPassword.toString().toCharArray(), parts[2].getBytes(StandardCharsets.UTF_8),
                    iterations, expected.length * 8);
            var actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException | GeneralSecurityException e) {
            return false;
        }
    }
}
