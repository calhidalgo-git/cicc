package com.cicc.platform.content.infrastructure;

import com.cicc.platform.content.infrastructure.pages.PageFileParser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The format of the theory files, the same as {@code memoria/contenido/README.md}.
 */
class PageFileParserTest {

    @Test
    void markdownHasTitleIntroductionAndOneBlockPerHeading() {
        var page = PageFileParser.parse("glossary.md", String.join("\n",
                "﻿# Glosario de prueba",
                "",
                "Introducción con **negrita** y <b>html</b>.",
                "",
                "## Qué es un caso",
                "",
                "- Identificador `CP-001`",
                "- Resultado *esperado*",
                "",
                "### Detalle",
                "1. Uno",
                "2. Dos",
                "",
                "## Enlaces",
                "",
                "[Guía](https://ejemplo.invalid) y [malo](javascript:alert(1))",
                ""));
        assertThat(page.slug()).isEqualTo("glossary");
        assertThat(page.title()).isEqualTo("Glosario de prueba");
        assertThat(page.introHtml()).isEqualTo("<p>Introducción con <strong>negrita</strong> y &lt;b&gt;html&lt;/b&gt;.</p>");
        assertThat(page.blocks()).hasSize(2);
        assertThat(page.blocks().get(0)[0]).isEqualTo("Qué es un caso");
        assertThat(page.blocks().get(0)[1]).isEqualTo(String.join("\n",
                "<ul><li>Identificador <code>CP-001</code></li><li>Resultado <em>esperado</em></li></ul>",
                "<h3>Detalle</h3>",
                "<ol><li>Uno</li><li>Dos</li></ol>"));
        assertThat(page.blocks().get(1)[1])
                .contains("<a href=\"https://ejemplo.invalid\">Guía</a>")
                .doesNotContain("href=\"javascript");
        assertThat(page.hash()).hasSize(64);
    }

    @Test
    void htmlUsesH1AsTitleAndH2AsBlocks() {
        var page = PageFileParser.parse("tools.html",
                "<h1>Herramientas</h1><p>Intro</p><h2>Clear<b>Quest</b></h2><p>Uno</p><h2>Jira &amp; otros</h2><p>Dos</p>");
        assertThat(page.title()).isEqualTo("Herramientas");
        assertThat(page.introHtml()).isEqualTo("<p>Intro</p>");
        assertThat(page.blocks()).extracting(block -> block[0]).containsExactly("ClearQuest", "Jira & otros");
        assertThat(page.blocks().get(1)[1]).isEqualTo("<p>Dos</p>");
    }

    @Test
    void sameTextGivesTheSameHashAndABlockNeedsATitle() {
        assertThat(PageFileParser.parse("a.md", "Hola").hash()).isEqualTo(PageFileParser.parse("a.md", "﻿Hola").hash());
        assertThatThrownBy(() -> PageFileParser.parse("a.html", "<h2> </h2><p>x</p>"))
                .hasMessage("a.html: hay un bloque sin título.");
    }
}
