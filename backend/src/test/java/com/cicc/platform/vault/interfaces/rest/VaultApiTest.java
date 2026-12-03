package com.cicc.platform.vault.interfaces.rest;

import com.cicc.platform.vault.application.VaultService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.cicc.platform.support.ApiTestSupport.bearer;
import static com.cicc.platform.support.ApiTestSupport.nextNumber;
import static com.cicc.platform.support.ApiTestSupport.tokenFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Protected data over H2 with a fictitious Fernet key.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VaultApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VaultService vaultService;

    @Test
    void editorRevealsASecretAndTheRevealIsAudited() throws Exception {
        var value = "Clave-Ficticia-" + nextNumber();
        var secret = vaultService.protect(value, "Guía de ingreso");
        assertThat(secret.getCiphertext()).doesNotContain(value).startsWith("gAAAAA");
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        mockMvc.perform(post("/api/v1/secrets/%d/revelations".formatted(secret.getId())).header("Authorization", bearer(editor)))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.value").value(value));
        mockMvc.perform(get("/api/v1/audit-records").header("Authorization", bearer(tokenFor(mockMvc, "ROLE_EVALUATOR"))))
                .andExpect(jsonPath("$[*].action").value(hasItem("Consulta dato protegido %d (Guía de ingreso)".formatted(secret.getId()))));
    }

    @Test
    void theSameValueIsStoredOnce() {
        var value = "Repetida-" + nextNumber();
        assertThat(vaultService.protect(value, "a").getId()).isEqualTo(vaultService.protect(value, "b").getId());
    }

    @Test
    void participantCannotRevealAndAnUnknownSecretGives404() throws Exception {
        var secret = vaultService.protect("Otra-" + nextNumber(), "x");
        mockMvc.perform(post("/api/v1/secrets/%d/revelations".formatted(secret.getId()))
                        .header("Authorization", bearer(tokenFor(mockMvc, "ROLE_PARTICIPANT"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/secrets/999999/revelations").header("Authorization", bearer(tokenFor(mockMvc, "ROLE_EDITOR"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void assetsAreEncryptedOnDiskAndServedDecrypted() throws Exception {
        var content = ("imagen ficticia " + nextNumber()).getBytes(StandardCharsets.UTF_8);
        var asset = vaultService.storeAsset(content, "image/png");
        assertThat(vaultService.storeAsset(content, "image/png").getId()).isEqualTo(asset.getId());
        var onDisk = Files.readAllBytes(Path.of("target/test-storage").resolve(asset.getFilePath()));
        assertThat(new String(onDisk, StandardCharsets.US_ASCII)).startsWith("gAAAAA");
        mockMvc.perform(get("/api/v1/private-assets/%s".formatted(asset.getKey()))
                        .header("Authorization", bearer(tokenFor(mockMvc, "ROLE_PARTICIPANT"))))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Cache-Control", containsString("private")))
                .andExpect(content().bytes(content));
    }

    @Test
    void unknownOrMalformedAssetKeysGive404AndAssetsNeedAToken() throws Exception {
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(get("/api/v1/private-assets/%s".formatted("0".repeat(64))).header("Authorization", bearer(participant)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/private-assets/no-es-una-clave").header("Authorization", bearer(participant)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/private-assets/%s".formatted("0".repeat(64))))
                .andExpect(status().isUnauthorized());
    }
}
