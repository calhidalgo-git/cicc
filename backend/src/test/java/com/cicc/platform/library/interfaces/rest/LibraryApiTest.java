package com.cicc.platform.library.interfaces.rest;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static com.cicc.platform.support.ApiTestSupport.adminToken;
import static com.cicc.platform.support.ApiTestSupport.bearer;
import static com.cicc.platform.support.ApiTestSupport.nextNumber;
import static com.cicc.platform.support.ApiTestSupport.tokenFor;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The library and audit contexts over H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LibraryApiTest {
    @Autowired
    private MockMvc mockMvc;

    private Integer createResource(String token, String json) throws Exception {
        var body = mockMvc.perform(post("/api/v1/resources")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void participantsOnlySeePublishedResources() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var tag = "oculto" + nextNumber();
        var hidden = createResource(editor, "{\"title\": \"Borrador %s\", \"area\": \"Transversal\", \"description\": \"x\", \"published\": false}".formatted(tag));
        mockMvc.perform(get("/api/v1/resources").param("q", tag).header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/v1/resources/%d".formatted(hidden)).header("Authorization", bearer(participant)))
                .andExpect(status().isNotFound());
        // Asking for all=true without change_resource still hides it.
        mockMvc.perform(get("/api/v1/resources").param("q", tag).param("all", "true").header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/v1/resources").param("q", tag).param("all", "true").header("Authorization", bearer(editor)))
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/v1/resources/%d".formatted(hidden)).header("Authorization", bearer(editor)))
                .andExpect(status().isOk());
    }

    @Test
    void filtersByTextAreaAndKind() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var tag = "Filtro" + nextNumber();
        createResource(editor, "{\"title\": \"Video %s\", \"area\": \"Mainframe\", \"kind\": \"Video\", \"description\": \"Batch\"}".formatted(tag));
        createResource(editor, "{\"title\": \"Doc\", \"area\": \"Distribuido\", \"description\": \"Contiene %s en minúsculas\"}".formatted(tag.toLowerCase()));
        mockMvc.perform(get("/api/v1/resources").param("q", tag).header("Authorization", bearer(editor)))
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/v1/resources").param("q", tag).param("area", "Mainframe").header("Authorization", bearer(editor)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].kind").value("Video"));
        mockMvc.perform(get("/api/v1/resources").param("kind", "Video").header("Authorization", bearer(editor)))
                .andExpect(jsonPath("$[*].kind").value(everyItem(org.hamcrest.Matchers.is("Video"))));
    }

    @Test
    void moduleKindShowsTheModuleNameAndALinkedPathShowsItsTitle() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var glossary = createResource(editor, "{\"title\": \"CICS\", \"area\": \"Transversal\", \"kind\": \"glossary\", \"description\": \"Gestor de transacciones\"}");
        mockMvc.perform(get("/api/v1/resources/%d".formatted(glossary)).header("Authorization", bearer(editor)))
                .andExpect(jsonPath("$.resource.displayKind").value("Glosario"));
        var path = mockMvc.perform(get("/api/v1/learning-paths/qa-avanzado").header("Authorization", bearer(editor)))
                .andReturn().getResponse().getContentAsString();
        Integer pathId = JsonPath.read(path, "$.id");
        var linked = createResource(editor, "{\"title\": \"Checklist de pruebas de API REST\", \"area\": \"Distribuido\", \"description\": \"x\", \"learningPathId\": %d}".formatted(pathId));
        mockMvc.perform(get("/api/v1/resources/%d".formatted(linked)).header("Authorization", bearer(editor)))
                .andExpect(jsonPath("$.resource.displayTitle").value("QA Avanzado y Especialización"))
                .andExpect(jsonPath("$.resource.learningPathSlug").value("qa-avanzado"));
    }

    @Test
    void invalidDataIsRejected() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        mockMvc.perform(post("/api/v1/resources").header("Authorization", bearer(editor)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"X\", \"area\": \"Nube\", \"description\": \"x\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/resources").header("Authorization", bearer(editor)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"X\", \"area\": \"Mainframe\", \"description\": \"x\", \"url\": \"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/resources").header("Authorization", bearer(editor)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"X\", \"area\": \"Mainframe\", \"description\": \"x\", \"learningPathId\": 999999}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void participantCannotCreateResources() throws Exception {
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(post("/api/v1/resources").header("Authorization", bearer(participant)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"X\", \"area\": \"Mainframe\", \"description\": \"x\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void versionsAreNumberedAndTheDownloadIsAudited() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var resource = createResource(editor, "{\"title\": \"Guía con archivo %d\", \"area\": \"Mainframe\", \"description\": \"x\"}".formatted(nextNumber()));
        var file = new MockMultipartFile("file", "guía de jcl.txt", "text/plain", "JOB CARD".getBytes(StandardCharsets.UTF_8));
        var first = mockMvc.perform(multipart("/api/v1/resources/%d/versions".formatted(resource)).file(file)
                        .param("notes", "Primera").header("Authorization", bearer(editor)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.hasFile").value(true))
                .andReturn().getResponse().getContentAsString();
        mockMvc.perform(multipart("/api/v1/resources/%d/versions".formatted(resource))
                        .param("notes", "Segunda, sin archivo").header("Authorization", bearer(editor)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(2));
        mockMvc.perform(multipart("/api/v1/resources/%d/versions".formatted(resource))
                        .param("number", "1").param("notes", "Repetida").header("Authorization", bearer(editor)))
                .andExpect(status().isConflict());
        Integer versionId = JsonPath.read(first, "$.id");
        mockMvc.perform(get("/api/v1/resource-versions/%d/file".formatted(versionId)).header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(content().bytes("JOB CARD".getBytes(StandardCharsets.UTF_8)));
        mockMvc.perform(get("/api/v1/resources/%d".formatted(resource)).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.versions.length()").value(2))
                .andExpect(jsonPath("$.resource.versionCount").value(2));
        mockMvc.perform(get("/api/v1/audit-records").header("Authorization", bearer(adminToken(mockMvc))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].action").value(hasItem("Descarga recurso %d versión 1".formatted(resource))));
    }

    @Test
    void versionWithoutFileOrUnpublishedResourceCannotBeDownloaded() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var resource = createResource(editor, "{\"title\": \"Sin publicar %d\", \"area\": \"Mainframe\", \"description\": \"x\", \"published\": false}".formatted(nextNumber()));
        var file = new MockMultipartFile("file", "a.txt", "text/plain", "x".getBytes(StandardCharsets.UTF_8));
        var version = mockMvc.perform(multipart("/api/v1/resources/%d/versions".formatted(resource)).file(file)
                        .param("notes", "x").header("Authorization", bearer(editor)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer versionId = JsonPath.read(version, "$.id");
        mockMvc.perform(get("/api/v1/resource-versions/%d/file".formatted(versionId)).header("Authorization", bearer(editor)))
                .andExpect(status().isNotFound());
    }

    @Test
    void auditRequiresViewAuditAndAValidLimit() throws Exception {
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        mockMvc.perform(get("/api/v1/audit-records").header("Authorization", bearer(participant)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/audit-records").param("limit", "0").header("Authorization", bearer(evaluator)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/audit-records").param("limit", "5").header("Authorization", bearer(evaluator)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.lessThanOrEqualTo(5)));
    }

    @Test
    void storageNeverWritesOutsideItsFolder() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var resource = createResource(editor, "{\"title\": \"Ruta mala %d\", \"area\": \"Mainframe\", \"description\": \"x\"}".formatted(nextNumber()));
        var file = new MockMultipartFile("file", "../../fuera.txt", "text/plain", "dentro".getBytes(StandardCharsets.UTF_8));
        var version = mockMvc.perform(multipart("/api/v1/resources/%d/versions".formatted(resource)).file(file)
                        .param("notes", "x").header("Authorization", bearer(editor)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer versionId = JsonPath.read(version, "$.id");
        // The file was stored inside the storage folder and is served from there.
        mockMvc.perform(get("/api/v1/resource-versions/%d/file".formatted(versionId)).header("Authorization", bearer(editor)))
                .andExpect(status().isOk())
                .andExpect(content().bytes("dentro".getBytes(StandardCharsets.UTF_8)));
        org.assertj.core.api.Assertions.assertThat(java.nio.file.Files.exists(java.nio.file.Path.of("target/fuera.txt"))).isFalse();
    }
}
