package com.cicc.platform.iam.interfaces.rest;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.sql.Timestamp;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sign-in lock (5 failures per username and address lock 15 minutes, replacement of D14),
 * activation of accounts and the audit of access events. Each test uses its own usernames.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountSecurityApiTest {
    private static final String ADMIN_PASSWORD = "AdminPrueba!2026";
    private static final String PASSWORD = "Calidad2026!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private ResultActions attempt(String username, String password, String address) throws Exception {
        return mockMvc.perform(post("/api/v1/tokens")
                .with(request -> {
                    request.setRemoteAddr(address);
                    return request;
                })
                .header("Accept-Language", "es")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password)));
    }

    private String signIn(String username, String password) throws Exception {
        var result = attempt(username, password, "127.0.0.1").andExpect(status().isOk()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }

    private Integer createUser(String adminToken, String username) throws Exception {
        var result = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\", \"roles\": [\"ROLE_PARTICIPANT\"]}"
                                .formatted(username, PASSWORD)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    private ResultActions setActive(String token, Object userId, String body) throws Exception {
        return mockMvc.perform(put("/api/v1/users/%s/activation".formatted(userId))
                .header("Authorization", "Bearer " + token)
                .header("Accept-Language", "es")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private void failFourTimes(String username, String address) throws Exception {
        for (int i = 0; i < 4; i++) {
            attempt(username, "equivocada-" + i, address).andExpect(status().isUnauthorized());
        }
    }

    private int auditCount(String action) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM audit_records WHERE action = ?", Integer.class, action);
    }

    @Test
    void fifthFailureLocksEvenWithTheRightPassword() throws Exception {
        createUser(signIn("admin", ADMIN_PASSWORD), "bloqueo.uno");
        failFourTimes("bloqueo.uno", "10.1.0.1");
        attempt("bloqueo.uno", "equivocada-5", "10.1.0.1")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"))
                .andExpect(jsonPath("$.details").value("15"))
                .andExpect(jsonPath("$.detail").value("Demasiados intentos fallidos. Vuelve a intentarlo en 15 minutos"));
        attempt("bloqueo.uno", PASSWORD, "10.1.0.1").andExpect(status().isTooManyRequests());
        // The lock is for this username from this address only.
        attempt("bloqueo.uno", PASSWORD, "10.1.0.2").andExpect(status().isOk());
    }

    @Test
    void lockEndsWhenItsTimeHasPassed() throws Exception {
        createUser(signIn("admin", ADMIN_PASSWORD), "bloqueo.dos");
        failFourTimes("bloqueo.dos", "10.2.0.1");
        attempt("bloqueo.dos", "equivocada-5", "10.2.0.1").andExpect(status().isTooManyRequests());
        jdbcTemplate.update(
                "UPDATE login_failures SET locked_until = ? WHERE username = ?",
                Timestamp.from(Instant.now().minusSeconds(1)), "bloqueo.dos");
        attempt("bloqueo.dos", PASSWORD, "10.2.0.1").andExpect(status().isOk());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM login_failures WHERE username = ?", Integer.class, "bloqueo.dos")).isZero();
    }

    @Test
    void successfulSignInResetsTheCount() throws Exception {
        createUser(signIn("admin", ADMIN_PASSWORD), "bloqueo.tres");
        failFourTimes("bloqueo.tres", "10.3.0.1");
        attempt("bloqueo.tres", PASSWORD, "10.3.0.1").andExpect(status().isOk());
        failFourTimes("bloqueo.tres", "10.3.0.1");
        attempt("bloqueo.tres", PASSWORD, "10.3.0.1").andExpect(status().isOk());
    }

    @Test
    void unknownUsernamesAreLockedTooSoTheyLookTheSame() throws Exception {
        failFourTimes("nadie.existe", "10.4.0.1");
        attempt("nadie.existe", "equivocada-5", "10.4.0.1").andExpect(status().isTooManyRequests());
    }

    @Test
    void accessEventsAreAuditedWithoutThePassword() throws Exception {
        createUser(signIn("admin", ADMIN_PASSWORD), "auditada.uno");
        attempt("auditada.uno", "clave-secreta-1", "10.5.0.1").andExpect(status().isUnauthorized());
        signIn("auditada.uno", PASSWORD);
        failFourTimes("auditada.uno", "10.5.0.2");
        attempt("auditada.uno", "clave-secreta-5", "10.5.0.2").andExpect(status().isTooManyRequests());

        assertThat(auditCount("Intento fallido de inicio de sesión: auditada.uno")).isEqualTo(5);
        assertThat(auditCount("Inicio de sesión bloqueado: auditada.uno")).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_records a JOIN users u ON u.id = a.user_id "
                        + "WHERE u.username = ? AND a.action = 'Inicio de sesión'",
                Integer.class, "auditada.uno")).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_records WHERE action LIKE '%clave-secreta%'", Integer.class)).isZero();
    }

    @Test
    void deactivatedUserCannotSignInAndLosesItsToken() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        var userId = createUser(adminToken, "inactiva.uno");
        var userToken = signIn("inactiva.uno", PASSWORD);

        setActive(adminToken, userId, "{\"active\": false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        attempt("inactiva.uno", PASSWORD, "127.0.0.1").andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isUnauthorized());
        assertThat(auditCount("Desactiva cuenta inactiva.uno")).isEqualTo(1);

        setActive(adminToken, userId, "{\"active\": true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        signIn("inactiva.uno", PASSWORD);
        assertThat(auditCount("Activa cuenta inactiva.uno")).isEqualTo(1);
    }

    @Test
    void reactivatingLiftsTheLock() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        var userId = createUser(adminToken, "bloqueo.cuatro");
        failFourTimes("bloqueo.cuatro", "127.0.0.1");
        attempt("bloqueo.cuatro", "equivocada-5", "127.0.0.1").andExpect(status().isTooManyRequests());
        setActive(adminToken, userId, "{\"active\": true}").andExpect(status().isOk());
        signIn("bloqueo.cuatro", PASSWORD);
    }

    @Test
    void administratorCannotDeactivateItself() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        var me = mockMvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + adminToken))
                .andReturn().getResponse().getContentAsString();
        Integer adminId = JsonPath.read(me, "$.id");
        setActive(adminToken, adminId, "{\"active\": false}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
        signIn("admin", ADMIN_PASSWORD);
    }

    @Test
    void activationNeedsManageUsersAValueAndAnExistingUser() throws Exception {
        var adminToken = signIn("admin", ADMIN_PASSWORD);
        var userId = createUser(adminToken, "inactiva.dos");
        var userToken = signIn("inactiva.dos", PASSWORD);
        setActive(userToken, userId, "{\"active\": false}").andExpect(status().isForbidden());
        setActive(adminToken, userId, "{}").andExpect(status().isBadRequest());
        setActive(adminToken, 999999, "{\"active\": false}").andExpect(status().isNotFound());
    }

    @Test
    void passwordMigratedFromDjangoWorksAndIsSavedAgainWithBCrypt() throws Exception {
        createUser(signIn("admin", ADMIN_PASSWORD), "migrada.uno");
        // pbkdf2_sha256 of "Migrada2026!" with salt "salfijo123" and 1000 iterations, as Django stores it.
        jdbcTemplate.update("update users set password = ? where username = ?",
                "pbkdf2_sha256$1000$salfijo123$jMfx3ufxgikAaNJ3efK4G9aSV44rFzIfsFDqU5J+1rk=", "migrada.uno");
        attempt("migrada.uno", "otra-clave-1", "10.6.0.1").andExpect(status().isUnauthorized());
        signIn("migrada.uno", "Migrada2026!");
        assertThat(jdbcTemplate.queryForObject("select password from users where username = ?", String.class, "migrada.uno"))
                .startsWith("$2");
        signIn("migrada.uno", "Migrada2026!");
    }
}
