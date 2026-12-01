package com.cicc.platform.shared.infrastructure.storage;

import com.cicc.platform.shared.application.storage.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.Optional;
import java.util.UUID;

/**
 * Stores private files on disk under {@code cicc.storage.dir}. A path can never leave that folder.
 */
@Service
public class LocalFileStorageService implements FileStorageService {
    private final Path root;

    public LocalFileStorageService(@Value("${cicc.storage.dir}") String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
    }

    @Override
    public String store(String folder, String fileName, byte[] content) {
        var name = UUID.randomUUID().toString().substring(0, 8) + "-" + cleanName(fileName);
        var relative = folder + "/" + name;
        var target = resolve(relative);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
        } catch (IOException e) {
            throw new UncheckedIOException("The file could not be stored", e);
        }
        return relative;
    }

    @Override
    public Optional<byte[]> read(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return Optional.empty();
        }
        var target = resolve(relativePath);
        if (!Files.isRegularFile(target)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readAllBytes(target));
        } catch (IOException e) {
            throw new UncheckedIOException("The file could not be read", e);
        }
    }

    private Path resolve(String relativePath) {
        var target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("validation.storage.path");
        }
        return target;
    }

    static String cleanName(String fileName) {
        var unified = fileName == null ? "" : fileName.replace('\\', '/');
        var base = unified.substring(unified.lastIndexOf('/') + 1);
        var ascii = Normalizer.normalize(base, Normalizer.Form.NFKD).replaceAll("[^\\p{ASCII}]", "");
        var cleaned = ascii.replaceAll("[^A-Za-z0-9._-]", "_").replaceAll("^\\.+", "");
        if (cleaned.length() > 100) {
            cleaned = cleaned.substring(cleaned.length() - 100);
        }
        return cleaned.isBlank() ? "archivo" : cleaned;
    }
}
