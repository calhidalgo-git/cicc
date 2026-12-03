package com.cicc.platform.content.application;

import com.cicc.platform.content.application.commandservices.SectionPageCommandService;
import com.cicc.platform.content.domain.model.commands.LoadSectionPagesCommand;
import com.cicc.platform.content.domain.model.commands.UpdateSectionPageCommand;
import com.cicc.platform.content.domain.model.valueobjects.PageOrigin;
import com.cicc.platform.content.domain.repositories.SectionPageRepository;
import com.cicc.platform.content.infrastructure.pages.PageFileParser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Loading the theory files: the same rules as load_pages in Django.
 */
@SpringBootTest
@ActiveProfiles("test")
class LoadSectionPagesTest {
    @Autowired
    private SectionPageCommandService sectionPageCommandService;

    @Autowired
    private SectionPageRepository sectionPageRepository;

    @Test
    void filesAreLoadedOnceEditedPagesAreKeptAndUnknownFilesSkipped() {
        var incidents = PageFileParser.parse("incidents.md", "Intro.\n\n## Bloque uno\n\nTexto.\n");
        var unknown = PageFileParser.parse("no-es-seccion.md", "Nada.");
        var first = sectionPageCommandService.handle(new LoadSectionPagesCommand(List.of(incidents, unknown), false));
        assertThat(first.loaded()).isEqualTo(1);
        assertThat(first.unknown()).containsExactly("no-es-seccion.md");
        var page = sectionPageRepository.findBySlug("incidents").orElseThrow();
        assertThat(page.getOrigin()).isEqualTo(PageOrigin.FILE);
        assertThat(page.getTitle()).isEqualTo("Incidentes y soluciones");
        assertThat(page.getBlocks()).hasSize(1);

        // The same file again is not written.
        assertThat(sectionPageCommandService.handle(new LoadSectionPagesCommand(List.of(incidents), false)).loaded()).isZero();

        // A page edited by the Editor is kept, unless force.
        sectionPageCommandService.handle(new UpdateSectionPageCommand("incidents", "Editada", "<p>Mía</p>", List.of()), null);
        var changed = PageFileParser.parse("incidents.md", "# Desde archivo\n\nOtra intro.\n");
        var kept = sectionPageCommandService.handle(new LoadSectionPagesCommand(List.of(changed), false));
        assertThat(kept.loaded()).isZero();
        assertThat(kept.kept()).containsExactly("incidents");
        assertThat(sectionPageRepository.findBySlug("incidents").orElseThrow().getTitle()).isEqualTo("Editada");

        var forced = sectionPageCommandService.handle(new LoadSectionPagesCommand(List.of(changed), true));
        assertThat(forced.loaded()).isEqualTo(1);
        var replaced = sectionPageRepository.findBySlug("incidents").orElseThrow();
        assertThat(replaced.getTitle()).isEqualTo("Desde archivo");
        assertThat(replaced.getOrigin()).isEqualTo(PageOrigin.FILE);
        assertThat(replaced.getUpdatedByUserId()).isNull();
        assertThat(replaced.getBlocks()).isEmpty();
    }
}
