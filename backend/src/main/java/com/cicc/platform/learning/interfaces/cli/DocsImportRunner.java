package com.cicc.platform.learning.interfaces.cli;

import com.cicc.platform.learning.application.commandservices.DocsImportCommandService;
import com.cicc.platform.learning.domain.model.commands.ImportDocsCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * Replaces {@code manage.py import_docs}: when the application starts with
 * {@code --cicc.import.manifest=<ruta>}, it imports the documentation of the area.
 * <ul>
 *     <li>{@code --cicc.import.source=<carpeta>} replaces the {@code source} of the manifest.</li>
 *     <li>{@code --cicc.import.update=true} rewrites the lessons that already exist.</li>
 *     <li>{@code --cicc.import.exit=true} stops the application after importing (exit code 1 on error).</li>
 * </ul>
 */
@Component
@Slf4j
public class DocsImportRunner implements ApplicationRunner {
    private final DocsImportCommandService docsImportCommandService;
    private final ConfigurableApplicationContext context;
    private final String manifest;
    private final String source;
    private final boolean update;
    private final boolean exit;

    public DocsImportRunner(DocsImportCommandService docsImportCommandService,
                            ConfigurableApplicationContext context,
                            @Value("${cicc.import.manifest:}") String manifest,
                            @Value("${cicc.import.source:}") String source,
                            @Value("${cicc.import.update:false}") boolean update,
                            @Value("${cicc.import.exit:false}") boolean exit) {
        this.docsImportCommandService = docsImportCommandService;
        this.context = context;
        this.manifest = manifest;
        this.source = source;
        this.update = update;
        this.exit = exit;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (manifest == null || manifest.isBlank()) {
            return;
        }
        var command = new ImportDocsCommand(Path.of(manifest), source == null || source.isBlank() ? null : Path.of(source), update);
        var result = docsImportCommandService.handle(command);
        var ok = switch (result) {
            case Result.Success<DocsImportCommandService.ImportSummary, ApplicationError> success -> {
                var s = success.value();
                log.info("Documentación importada. Rutas creadas: {}; actualizadas: {}. Lecciones creadas: {}; "
                                + "actualizadas: {}; sin tocar: {}. Datos protegidos nuevos: {}; imágenes cifradas nuevas: {}. Temas asignados: {}.",
                        s.paths(), s.pathsUpdated(), s.lessons(), s.lessonsUpdated(), s.skipped(), s.secrets(), s.assets(), s.topics());
                s.missingImages().forEach(missing -> log.warn("Imagen no encontrada: {}", missing));
                yield true;
            }
            case Result.Failure<DocsImportCommandService.ImportSummary, ApplicationError> failure -> {
                log.error("No se importó la documentación: {}", failure.error().details());
                yield false;
            }
        };
        if (exit) {
            ExitCodeGenerator code = () -> ok ? 0 : 1;
            System.exit(SpringApplication.exit(context, code));
        }
    }
}
