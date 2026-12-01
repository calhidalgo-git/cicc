package com.cicc.platform.iam.infrastructure;

import com.cicc.platform.iam.infrastructure.tokens.jwt.services.TokenServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Secure by default: production refuses a short secret and the public development secret.
 */
class JwtSecretValidationTest {
    private static final String DEVELOPMENT_SECRET = "clave-de-desarrollo-cicc-no-usar-en-produccion-0123456789";

    private TokenServiceImpl serviceWith(String secret, String... profiles) {
        var environment = new MockEnvironment();
        environment.setActiveProfiles(profiles);
        var service = new TokenServiceImpl(environment);
        ReflectionTestUtils.setField(service, "secret", secret);
        return service;
    }

    @Test
    void productionRejectsTheDevelopmentSecret() {
        var service = serviceWith(DEVELOPMENT_SECRET, "prod");
        assertThatThrownBy(() -> ReflectionTestUtils.invokeMethod(service, "validateSecret"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void shortSecretIsRejectedInAnyProfile() {
        var service = serviceWith("corta", "dev");
        assertThatThrownBy(() -> ReflectionTestUtils.invokeMethod(service, "validateSecret"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void developmentSecretIsAcceptedInDev() {
        var service = serviceWith(DEVELOPMENT_SECRET, "dev");
        assertThatCode(() -> ReflectionTestUtils.invokeMethod(service, "validateSecret")).doesNotThrowAnyException();
    }

    @Test
    void longRandomSecretIsAcceptedInProduction() {
        var service = serviceWith("x9T2k7Qw4mZ8pL1vB6nR3cY5hJ0dF7sG2aE9uW4qK8", "prod");
        assertThatCode(() -> ReflectionTestUtils.invokeMethod(service, "validateSecret")).doesNotThrowAnyException();
    }
}
