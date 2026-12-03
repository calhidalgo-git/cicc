package com.cicc.platform.iam.domain;

import com.cicc.platform.iam.domain.model.commands.ChangePasswordCommand;
import com.cicc.platform.iam.domain.model.commands.CreateUserCommand;
import com.cicc.platform.iam.domain.model.entities.Role;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Validation of the user commands: the same password rules as the Django validators.
 */
class UserCommandsTest {

    @Test
    void validCommandIsAccepted() {
        assertThatCode(() -> new CreateUserCommand("ana.torres", "Calidad2026!", "Ana Torres", List.of()))
                .doesNotThrowAnyException();
    }

    @Test
    void shortPasswordIsRejected() {
        assertThatThrownBy(() -> new CreateUserCommand("ana", "Corta1!", "", List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("validation.user.password.length");
    }

    @Test
    void numericPasswordIsRejected() {
        assertThatThrownBy(() -> new CreateUserCommand("ana", "12345678", "", List.of()))
                .hasMessage("validation.user.password.numeric");
    }

    @Test
    void passwordEqualToTheUsernameIsRejected() {
        assertThatThrownBy(() -> new CreateUserCommand("ana.torres", "ANA.TORRES", "", List.of()))
                .hasMessage("validation.user.password.same-as-username");
    }

    @Test
    void usernameWithSpacesIsRejected() {
        assertThatThrownBy(() -> new CreateUserCommand("ana torres", "Calidad2026!", "", List.of()))
                .hasMessage("validation.user.username.format");
    }

    @Test
    void unknownRoleIsRejected() {
        assertThatThrownBy(() -> Role.toRoleFromName("ROLE_USER"))
                .hasMessage("validation.user.role.unknown");
    }

    @Test
    void newPasswordMustBeDifferentFromTheCurrentOne() {
        assertThatThrownBy(() -> new ChangePasswordCommand("ana", "Calidad2026!", "Calidad2026!"))
                .hasMessage("validation.user.password.unchanged");
    }
}
