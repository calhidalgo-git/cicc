package com.cicc.platform.vault.interfaces.cli;

import com.cicc.platform.vault.infrastructure.crypto.FernetDataCipher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Replaces {@code manage.py generate_data_key --print}: with {@code --cicc.generate-data-key=true}
 * the application prints a new CICC_DATA_KEY and stops. It never changes the key in use: replacing
 * it leaves the encrypted passwords and images unreadable.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DataKeyRunner implements ApplicationRunner {
    private final ConfigurableApplicationContext context;
    private final boolean generate;
    private final boolean keyInUse;

    public DataKeyRunner(ConfigurableApplicationContext context,
                         @Value("${cicc.generate-data-key:false}") boolean generate,
                         @Value("${cicc.data-key:}") String dataKey) {
        this.context = context;
        this.generate = generate;
        this.keyInUse = dataKey != null && !dataKey.isBlank();
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!generate) {
            return;
        }
        if (keyInUse) {
            System.out.println("Ya hay una CICC_DATA_KEY en uso: no la reemplaces, o lo cifrado dejará de leerse.");
        }
        System.out.println("CICC_DATA_KEY=" + FernetDataCipher.newKey());
        System.out.println("Guárdala como variable de entorno y haz una copia en un lugar seguro, separado del respaldo de la base.");
        System.exit(SpringApplication.exit(context, () -> 0));
    }
}
