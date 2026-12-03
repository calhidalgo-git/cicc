package com.cicc.platform.content.infrastructure.pages;

import com.cicc.platform.content.application.internal.outboundservices.pages.PageFileSource;
import com.cicc.platform.content.domain.model.valueobjects.PageFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/**
 * Theory files in {@code src/main/resources/content/pages/}, the same folder as
 * {@code hub/content/pages/} in Django. {@code README.md} and the files that start with
 * {@code _} (like {@code _ejemplo.md}) are not loaded.
 */
@Component
public class ClasspathPageFileSource implements PageFileSource {
    private final String location;

    public ClasspathPageFileSource(@Value("${cicc.pages.location:classpath*:content/pages/*}") String location) {
        this.location = location;
    }

    @Override
    public List<PageFile> files() {
        Resource[] resources;
        try {
            resources = new PathMatchingResourcePatternResolver().getResources(location);
        } catch (IOException e) {
            return List.of();
        }
        var files = new ArrayList<PageFile>();
        var slugs = new HashSet<String>();
        var sorted = new ArrayList<>(List.of(resources));
        sorted.sort(Comparator.comparing(resource -> String.valueOf(resource.getFilename())));
        for (var resource : sorted) {
            var name = resource.getFilename();
            if (name == null || name.startsWith("_") || !(name.endsWith(".md") || name.endsWith(".html"))) {
                continue;
            }
            var slug = name.substring(0, name.lastIndexOf('.'));
            if (slug.equals("README")) {
                continue;
            }
            if (!slugs.add(slug)) {
                throw new IllegalArgumentException("Hay dos archivos para la sección «%s»: usa solo uno.".formatted(slug));
            }
            try (var stream = resource.getInputStream()) {
                files.add(PageFileParser.parse(name, new String(stream.readAllBytes(), StandardCharsets.UTF_8)));
            } catch (IOException e) {
                throw new UncheckedIOException("No se pudo leer " + name, e);
            }
        }
        return files;
    }
}
