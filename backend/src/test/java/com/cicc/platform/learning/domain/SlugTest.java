package com.cicc.platform.learning.domain;

import com.cicc.platform.learning.domain.model.valueobjects.Slug;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Same result as Django's slugify for the titles CICC uses.
 */
class SlugTest {

    @Test
    void removesAccentsAndDashesLikeDjango() {
        assertThat(Slug.fromTitle("Semana 1 – Introducción al QA").value()).isEqualTo("semana-1-introduccion-al-qa");
        assertThat(Slug.fromTitle("Certificación de un Requerimiento").value()).isEqualTo("certificacion-de-un-requerimiento");
    }

    @Test
    void titleWithoutLettersBecomesRuta() {
        assertThat(Slug.fromTitle("¡¿?!").value()).isEqualTo("ruta");
    }

    @Test
    void suffixIsAppended() {
        assertThat(Slug.fromTitle("Fundamentos QA").withSuffix(2).value()).isEqualTo("fundamentos-qa-2");
    }

    @Test
    void invalidSlugIsRejected() {
        assertThatThrownBy(() -> new Slug("con espacios")).hasMessage("validation.learning-path.slug.format");
        assertThatThrownBy(() -> new Slug("")).hasMessage("validation.learning-path.slug.blank");
    }
}
