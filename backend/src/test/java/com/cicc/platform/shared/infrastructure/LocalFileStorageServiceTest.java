package com.cicc.platform.shared.infrastructure;

import com.cicc.platform.shared.infrastructure.storage.LocalFileStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageServiceTest {
    @TempDir
    Path root;

    @Test
    void storesUnderTheFolderWithACleanUniqueName() throws Exception {
        var storage = new LocalFileStorageService(root.toString());
        var path = storage.store("resources/2026/11", "../../Guía de JCL.pdf", "x".getBytes(StandardCharsets.UTF_8));
        assertThat(path).startsWith("resources/2026/11/").endsWith("-Guia_de_JCL.pdf");
        assertThat(Files.exists(root.resolve(path))).isTrue();
        assertThat(storage.read(path)).contains("x".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void neverReadsOutsideTheFolder() {
        var storage = new LocalFileStorageService(root.toString());
        assertThatThrownBy(() -> storage.read("../secreto.txt")).isInstanceOf(IllegalArgumentException.class);
        assertThat(storage.read("no-existe.txt")).isEmpty();
    }
}
