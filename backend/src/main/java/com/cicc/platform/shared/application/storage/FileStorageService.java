package com.cicc.platform.shared.application.storage;

import java.util.Optional;

/**
 * Outbound port: private files (resource versions, encrypted attachments). They live outside the
 * web root, like private_storage/ in Django, and are only served through the API.
 */
public interface FileStorageService {
    /**
     * Stores a file.
     *
     * @param folder relative folder, for example {@code resources/2026/11}
     * @param fileName the original name; it is cleaned and made unique
     * @param content the bytes
     * @return the relative path to keep in the database
     */
    String store(String folder, String fileName, byte[] content);

    /**
     * Reads a stored file.
     *
     * @param relativePath the path returned by {@link #store}
     * @return the bytes, or empty when the file does not exist
     */
    Optional<byte[]> read(String relativePath);
}
