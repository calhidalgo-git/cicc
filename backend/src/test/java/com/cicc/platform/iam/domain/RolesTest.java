package com.cicc.platform.iam.domain;

import com.cicc.platform.iam.domain.model.aggregates.User;
import com.cicc.platform.iam.domain.model.entities.Role;
import com.cicc.platform.iam.domain.model.valueobjects.Permissions;
import com.cicc.platform.iam.domain.model.valueobjects.Roles;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static com.cicc.platform.iam.domain.model.valueobjects.Permissions.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The role matrix must match {@code hub/services/roles.py} of the Django application.
 */
class RolesTest {

    @Test
    void participantHasNoPermissions() {
        assertThat(Roles.ROLE_PARTICIPANT.permissions()).isEmpty();
    }

    @Test
    void editorWritesContentAndMenuTheoryButDoesNotSeeReports() {
        assertThat(Roles.ROLE_EDITOR.permissions()).contains(
                VIEW_RESOURCE, ADD_RESOURCE, CHANGE_RESOURCE,
                VIEW_RESOURCE_VERSION, ADD_RESOURCE_VERSION, CHANGE_RESOURCE_VERSION,
                VIEW_LEARNING_PATH, ADD_LEARNING_PATH, CHANGE_LEARNING_PATH,
                VIEW_LESSON, ADD_LESSON, CHANGE_LESSON,
                VIEW_SECTION_PAGE, CHANGE_SECTION_PAGE, VIEW_SECRET);
        assertThat(Roles.ROLE_EDITOR.permissions()).doesNotContain(
                VIEW_REPORTS, VIEW_AUDIT, EXPORT_BACKUP, MANAGE_USERS, CHANGE_QUESTION);
        assertThat(Roles.ROLE_EDITOR.permissions()).hasSize(15);
    }

    @Test
    void evaluatorManagesAssessmentsAndSeesReportsAndAudit() {
        assertThat(Roles.ROLE_EVALUATOR.permissions()).containsExactlyInAnyOrder(
                VIEW_QUESTION, ADD_QUESTION, CHANGE_QUESTION,
                VIEW_ASSESSMENT, ADD_ASSESSMENT, CHANGE_ASSESSMENT,
                VIEW_AUDIT, VIEW_REPORTS, VIEW_SECRET);
    }

    @Test
    void administratorHasEveryPermissionIncludingBackupAndUsers() {
        assertThat(Roles.ROLE_ADMIN.permissions()).isEqualTo(EnumSet.allOf(Permissions.class));
        assertThat(Roles.ROLE_ADMIN.permissions()).contains(EXPORT_BACKUP, VIEW_REPORTS, MANAGE_USERS);
    }

    @Test
    void permissionCodesAreTheDjangoCodenames() {
        assertThat(VIEW_REPORTS.code()).isEqualTo("view_reports");
        assertThat(CHANGE_SECTION_PAGE.code()).isEqualTo("change_sectionpage");
        assertThat(VIEW_RESOURCE_VERSION.code()).isEqualTo("view_resourceversion");
        assertThat(EXPORT_BACKUP.code()).isEqualTo("export_backup");
    }

    @Test
    void userWithSeveralRolesGetsTheUnionOfTheirPermissions() {
        var user = new User("ana", "hash", "Ana", List.of(new Role(Roles.ROLE_EDITOR), new Role(Roles.ROLE_EVALUATOR)));
        assertThat(user.getPermissions()).contains(CHANGE_LESSON, VIEW_REPORTS, VIEW_SECRET);
        assertThat(user.getPermissions()).doesNotContain(EXPORT_BACKUP, MANAGE_USERS);
    }

    @Test
    void newUserWithoutRolesIsAParticipant() {
        var user = new User("ana", "hash", "Ana", List.of());
        assertThat(user.getRoles()).extracting(Role::getName).containsExactly(Roles.ROLE_PARTICIPANT);
        assertThat(user.isActive()).isTrue();
    }
}
