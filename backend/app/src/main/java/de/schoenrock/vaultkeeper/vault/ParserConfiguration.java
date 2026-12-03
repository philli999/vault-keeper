package de.schoenrock.vaultkeeper.vault;

import de.schoenrock.vaultkeeper.parser.VaultReader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ParserConfiguration {

    @Bean
    VaultReader vaultReader(VaultProperties properties) {
        return new VaultReader(properties.ignoredFolders());
    }
}
