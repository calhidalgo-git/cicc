package com.cicc.platform.iam.interfaces.rest;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests of the iam API over H2, with the Flyway schema and the administrator
 * seeded at start-up (application-test.properties). Each test uses its own usernames.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IamApiTest {
    private static final String ADMIN_PASSWORD = "AdminPrueba!2026";

    @Autowired
    private MockMvc mockMvc;

    private String signIn(String username, String password) throws Exception {
        var result = mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }

    private void createUser(String adminToken, String username, String password, String role) throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\", \"fullName\": \"Persona de prueba\", \"roles\": [\"%s\"]}"
                                .formatted(username, password, role)))
                .andExpect(status().isCreated());
    }

    @Test
    void seededAdministratorSignsInWithEveryPermission() throws Exception {
        mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"%s\"}".formatted(ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.roles").value(hasItem("ROLE_ADMIN")))
                .andExpect(jsonPath("$.permissions").value(hasItem("manage_users")))
                .andExpect(jsonPath("$.permissions").value(hasItem("export_backup")));
    }

    @Test
    void wrongPasswordAndUnknownUserGiveTheSame401() throws Exception {
        mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"incorrecta-123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.details").value("Invalid username or password"));
        mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"no-existe\", \"password\": \"incorrecta-123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.details").value("Invalid username or password"));
    }

    @Test
    void protectedEndpointWithoutTokenGives401ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void thereIsNoPublicSignUp() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"intruso\", \"password\": \"Calidad2026!\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void administratorCreatesUsersAndDuplicatesAreRejected() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        createUser(adminToken, "editor.uno", "Calidad2026!", "ROLE_EDITOR");
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"editor.uno\", \"password\": \"Calidad2026!\", \"roles\": [\"ROLE_EDITOR\"]}"))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username").value(hasItem("editor.uno")));
    }

    @Test
    void invalidPasswordGives400WithTranslatedMessage() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"corta\", \"password\": \"1234\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("la contraseña debe tener entre 8 y 128 caracteres"));
    }

    @Test
    void unknownRoleGives400() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"rol.raro\", \"password\": \"Calidad2026!\", \"roles\": [\"ROLE_USER\"]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void participantCannotManageUsersButSeesItsOwnProfile() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        createUser(adminToken, "participante.uno", "Calidad2026!", "ROLE_PARTICIPANT");
        var token = signIn("participante.uno", "Calidad2026!");
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"otro\", \"password\": \"Calidad2026!\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/roles").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("participante.uno"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_PARTICIPANT"))
                .andExpect(jsonPath("$.permissions").isEmpty());
    }

    @Test
    void evaluatorSeesReportsButNotBackup() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        createUser(adminToken, "evaluador.uno", "Calidad2026!", "ROLE_EVALUATOR");
        var token = signIn("evaluador.uno", "Calidad2026!");
        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions").value(hasItem("view_reports")))
                .andExpect(jsonPath("$.permissions").value(not(hasItem("export_backup"))));
    }

    @Test
    void userChangesTheirOwnPassword() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        createUser(adminToken, "cambia.clave", "Calidad2026!", "ROLE_PARTICIPANT");
        var token = signIn("cambia.clave", "Calidad2026!");
        mockMvc.perform(put("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\": \"equivocada-1\", \"newPassword\": \"Pruebas2027#\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\": \"Calidad2026!\", \"newPassword\": \"Pruebas2027#\"}"))
                .andExpect(status().isNoContent());
        signIn("cambia.clave", "Pruebas2027#");
        mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"cambia.clave\", \"password\": \"Calidad2026!\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rolesListShowsTheFourRolesWithTheirPermissions() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        mockMvc.perform(get("/api/v1/roles").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[*].name").value(hasItem("ROLE_EVALUATOR")));
    }

    @Test
    void unknownUserIdGives404() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        mockMvc.perform(get("/api/v1/users/999999").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    void openApiDocumentIsPublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/tokens']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/me/password']").exists());
    }
}
