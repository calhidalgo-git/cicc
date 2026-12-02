package com.cicc.platform.learning.infrastructure;

import com.cicc.platform.learning.application.internal.outboundservices.docs.DocumentConverter;
import com.cicc.platform.learning.infrastructure.docs.CommonMarkDocumentConverter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The conversion of the documents of the area, with ficticious content: the same rules as
 * {@code docs_import.py} in Django.
 */
class CommonMarkDocumentConverterTest {
    private final CommonMarkDocumentConverter converter = new CommonMarkDocumentConverter();

    @TempDir
    Path source;

    /** Keeps what would be encrypted, and answers with a numbered mark. */
    private static final class Recorder implements DocumentConverter.ContentProtector {
        private final List<String> secrets = new ArrayList<>();
        private final List<String> images = new ArrayList<>();
        private final List<String> always;

        private Recorder(List<String> always) {
            this.always = always;
        }

        @Override
        public String protectSecret(String value, String context) {
            secrets.add(value);
            return "⟦secreto:%d⟧".formatted(secrets.size());
        }

        @Override
        public String storeImage(byte[] content, String fileName) {
            images.add(fileName);
            return "a".repeat(63) + images.size();
        }

        @Override
        public List<String> alwaysProtected() {
            return always;
        }
    }

    private Path write(String name, String text) throws IOException {
        var file = source.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text, StandardCharsets.UTF_8);
        return file;
    }

    @Test
    void titleComesFromTheFirstHeadingAndHeadingsStartAtH2() throws IOException {
        var file = write("guia_de_prueba.md", "---\ntitle: x\n---\n# Guía de prueba\n\n# Sección\n\n##### Detalle\n\nTexto.\n");
        var converted = converter.convert(file, source, "ctx", new Recorder(List.of()));
        assertThat(converted.title()).isEqualTo("Guía de prueba");
        assertThat(converted.html()).contains("<h2>Sección</h2>").contains("<h4>Detalle</h4>").doesNotContain("<h1>");
    }

    @Test
    void withoutHeadingTheTitleIsTheFileName() throws IOException {
        var file = write("Manual_de__ejemplo.md", "Texto sin título.\n");
        var converted = converter.convert(file, source, "ctx", new Recorder(List.of()));
        assertThat(converted.title()).isEqualTo("Manual de ejemplo");
    }

    @Test
    void labelledPasswordsAreProtectedButInstructionsAreNot() throws IOException {
        var file = write("claves.md", String.join("\n",
                "Usuario: demo",
                "Clave: Ficticia$2026",
                "**Password** = abc123 o xyz789",
                "Clave: Solicitar al analista",
                "Clave cert10$2099 para el ambiente",
                ""));
        var recorder = new Recorder(List.of());
        var converted = converter.convert(file, source, "ctx", recorder);
        assertThat(recorder.secrets).containsExactly("Ficticia$2026", "abc123", "xyz789", "cert10$2099");
        assertThat(converted.html())
                .contains("⟦secreto:1⟧")
                .contains("Solicitar al analista")
                .doesNotContain("Ficticia$2026")
                .doesNotContain("cert10$2099");
    }

    @Test
    void passwordColumnsLoneKeywordsAndExactValuesAreProtected() throws IOException {
        var file = write("tabla.md", String.join("\n",
                "| Usuario | PASSWORD |",
                "|---------|----------|",
                "| demo1   | Uno.2026 |",
                "",
                "> Contraseña",
                "> SinEtiqueta77",
                "",
                "El valor suelto zz-valor-fijo también.",
                ""));
        var recorder = new Recorder(List.of("zz-valor-fijo"));
        var converted = converter.convert(file, source, "ctx", recorder);
        assertThat(recorder.secrets).containsExactlyInAnyOrder("Uno.2026", "SinEtiqueta77", "zz-valor-fijo");
        assertThat(converted.html()).contains("<table>").contains("demo1").doesNotContain("Uno.2026");
    }

    @Test
    void imagesInsideTheSourceAreStoredAndTheOthersAreMarkedMissing() throws IOException {
        Files.createDirectories(source.resolve("tema/img"));
        Files.write(source.resolve("tema/img/paso 1.png"), new byte[]{1, 2, 3});
        Files.write(source.resolve("tema/img/paso2.png"), new byte[]{4, 5, 6});
        var file = write("tema/guia.md", String.join("\n",
                "![Paso uno](img/paso%201.png)",
                "",
                "<img src=\"img/paso2.png\" style=\"width:6in\" />",
                "",
                "![](img/no-existe.png)",
                "",
                "![](../../fuera.png)",
                ""));
        var recorder = new Recorder(List.of());
        var converted = converter.convert(file, source, "ctx", recorder);
        assertThat(recorder.images).containsExactly("paso 1.png", "paso2.png");
        assertThat(converted.html())
                .contains("<img src=\"/privado/" + "a".repeat(63) + "1/\" alt=\"Paso uno\" />")
                .contains("alt=\"Imagen del procedimiento\"")
                .contains("[imagen no disponible]")
                .doesNotContain("style=");
        assertThat(converted.missingImages()).containsExactly("guia.md: img/no-existe.png", "guia.md: ../../fuera.png");
    }

    @Test
    void codeBlocksKeepTheirTextAndPandocEscapesAreRemoved() throws IOException {
        var file = write("codigo.md", String.join("\n",
                "Monto de S/ 10\\$ y 5\\%.",
                "",
                "```",
                "SET PASS = \\$NOTOCAR",
                "```",
                ""));
        var recorder = new Recorder(List.of());
        var converted = converter.convert(file, source, "ctx", recorder);
        assertThat(converted.html()).contains("10$ y 5%").contains("<pre><code>");
        assertThat(recorder.secrets).containsExactly("\\$NOTOCAR");
    }

    @Test
    void foldersAreReadInNaturalOrder() {
        var names = new ArrayList<>(List.of(
                Path.of("modulo10.md"), Path.of("Modulo2.md"), Path.of("modulo1.md"), Path.of("anexo.md")));
        names.sort(CommonMarkDocumentConverter.NATURAL_ORDER);
        assertThat(names).extracting(Path::toString).containsExactly("anexo.md", "modulo1.md", "Modulo2.md", "modulo10.md");
    }
}
