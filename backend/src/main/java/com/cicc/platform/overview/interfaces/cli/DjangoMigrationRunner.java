package com.cicc.platform.overview.interfaces.cli;

import com.cicc.platform.overview.infrastructure.backup.ContentBackupRestorer;
import com.cicc.platform.overview.infrastructure.migration.DjangoBundleImporter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.io.UncheckedIOException;
import java.nio.file.Path;

/**
 * Phase 5: {@code --cicc.migrate.bundle=<carpeta>} imports the bundle of
 * {@code manage.py export_migration}, prints the comparison of the counts and stops the
 * application (exit code 1 on error or when a count does not match).
 */
@Component
@Slf4j
public class DjangoMigrationRunner implements ApplicationRunner {
    private final DjangoBundleImporter importer;
    private final ConfigurableApplicationContext context;
    private final String bundle;

    public DjangoMigrationRunner(DjangoBundleImporter importer, ConfigurableApplicationContext context,
                                 @Value("${cicc.migrate.bundle:}") String bundle) {
        this.importer = importer;
        this.context = context;
        this.bundle = bundle;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (bundle == null || bundle.isBlank()) {
            return;
        }
        var ok = false;
        try {
            var report = importer.importBundle(Path.of(bundle));
            log.info("Cuentas creadas: {}; ya existían: {} ({}). Archivos copiados: {}.",
                    report.createdUsers().size(), report.keptUsers().size(), String.join(", ", report.keptUsers()), report.files());
            report.counts().forEach((table, count) -> log.info("{} {}: Django {} · API {}",
                    count.ok() ? "OK " : "MAL", table, count.django(), count.api()));
            ok = report.countsMatch();
            if (!ok) {
                log.error("Los conteos no coinciden: revisa las tablas marcadas con MAL.");
            }
        } catch (ContentBackupRestorer.InvalidBackupException | ContentBackupRestorer.TargetNotEmptyException
                 | UncheckedIOException e) {
            log.error("No se migraron los datos: {}", e.getMessage());
        }
        var code = ok ? 0 : 1;
        System.exit(SpringApplication.exit(context, () -> code));
    }
}
