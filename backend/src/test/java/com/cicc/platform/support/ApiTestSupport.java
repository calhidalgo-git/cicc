package com.cicc.platform.support;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Helpers for the API tests: sign in and create users with a role through the real endpoints.
 * Usernames get a counter so tests sharing the Spring context never collide.
 */
public final class ApiTestSupport {
    public static final String ADMIN_PASSWORD = "AdminPrueba!2026";
    public static final String PASSWORD = "Calidad2026!";
    private static final AtomicInteger COUNTER = new AtomicInteger();

    private ApiTestSupport() {
    }

    public static String signIn(MockMvc mockMvc, String username, String password) throws Exception {
        var result = mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }

    public static String adminToken(MockMvc mockMvc) throws Exception {
        return signIn(mockMvc, "admin", ADMIN_PASSWORD);
    }

    /**
     * Creates a user with the role and returns a token for them.
     *
     * @param role for example ROLE_EDITOR
     * @return the JWT of the new user
     */
    public static String tokenFor(MockMvc mockMvc, String role) throws Exception {
        var username = role.toLowerCase().replace("role_", "") + "." + COUNTER.incrementAndGet();
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", bearer(adminToken(mockMvc)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\", \"roles\": [\"%s\"]}".formatted(username, PASSWORD, role)))
                .andExpect(status().isCreated());
        return signIn(mockMvc, username, PASSWORD);
    }

    public static String bearer(String token) {
        return "Bearer " + token;
    }

    public static int nextNumber() {
        return COUNTER.incrementAndGet();
    }
}
