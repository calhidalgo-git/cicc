package com.cicc.platform.shared.domain;

import com.cicc.platform.shared.domain.model.valueobjects.SafeHtml;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Same allow list as sanitize_html in hub/services/courses.py (decision D5).
 */
class SafeHtmlTest {
    private static final String PRIVATE_IMAGE = "/privado/" + "a".repeat(64) + "/";

    @Test
    void keepsAllowedTagsAndClasses() {
        var html = new SafeHtml("<h2 class=\"titulo\">Objetivo</h2><ul><li><strong>Uno</strong></li></ul><pre><code>SELECT 1</code></pre>");
        assertThat(html.html()).isEqualTo("<h2 class=\"titulo\">Objetivo</h2><ul><li><strong>Uno</strong></li></ul><pre><code>SELECT 1</code></pre>");
    }

    @Test
    void removesScriptsStylesAndEventAttributes() {
        var html = new SafeHtml("<p onclick=\"robar()\" style=\"color:red\">Hola</p><script>alert(1)</script><style>p{}</style>");
        assertThat(html.html()).isEqualTo("<p>Hola</p>");
    }

    @Test
    void imageOnlyPointsToAnEncryptedAttachment() {
        assertThat(new SafeHtml("<img src=\"https://example.com/x.png\" alt=\"x\">").html()).isEmpty();
        assertThat(new SafeHtml("<img alt=\"sin fuente\">").html()).isEmpty();
        assertThat(new SafeHtml("<img src=\"" + PRIVATE_IMAGE + "\" alt=\"captura\">").html())
                .isEqualTo("<img src=\"" + PRIVATE_IMAGE + "\" alt=\"captura\">");
    }

    @Test
    void linksKeepSafeSchemesAndRelativeAddresses() {
        assertThat(new SafeHtml("<a href=\"javascript:alert(1)\">x</a>").html()).doesNotContain("javascript");
        assertThat(new SafeHtml("<a href=\"https://example.com\">x</a>").html())
                .isEqualTo("<a href=\"https://example.com\" rel=\"noopener noreferrer\">x</a>");
        assertThat(new SafeHtml("<a href=\"/rutas/fundamentos-qa/\">x</a>").html())
                .isEqualTo("<a href=\"/rutas/fundamentos-qa/\" rel=\"noopener noreferrer\">x</a>");
    }

    @Test
    void textIsPlainWithNormalizedSpaces() {
        assertThat(new SafeHtml("<h2>Pruebas</h2>\n<p>de   <em>regresión</em> &amp; humo</p>").text())
                .isEqualTo("Pruebas de regresión & humo");
    }

    @Test
    void nullOrBlankIsEmpty() {
        assertThat(new SafeHtml(null).isEmpty()).isTrue();
        assertThat(new SafeHtml("   ").text()).isEmpty();
    }
}
