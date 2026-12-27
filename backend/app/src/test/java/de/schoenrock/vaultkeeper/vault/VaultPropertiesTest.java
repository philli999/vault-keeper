package de.schoenrock.vaultkeeper.vault;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class VaultPropertiesTest {

    @EnableConfigurationProperties(VaultProperties.class)
    static class Config {
    }

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner().withUserConfiguration(Config.class);

    @Test
    void failsWithoutPath() {
        runner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(context).getFailure().rootCause().hasMessageContaining("path");
        });
    }

    @Test
    void failsWithBlankPath() {
        runner.withPropertyValues("vaultkeeper.vault.path=")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void bindsPathAndDefaultIgnoredFolders() {
        runner.withPropertyValues("vaultkeeper.vault.path=irgendwo")
                .run(context -> {
                    assertThat(context).hasSingleBean(VaultProperties.class);
                    VaultProperties properties = context.getBean(VaultProperties.class);
                    assertThat(properties.vaultPath()).isEqualTo(Path.of("irgendwo"));
                    assertThat(properties.ignoredFolders()).containsExactlyInAnyOrder(
                            "z_compendium", "z_Templates", "zz_System", "1-DM_Screen", "_archiv", "_to_delete");
                });
    }

    @Test
    void bindsCommaSeparatedIgnoredFolders() {
        runner.withPropertyValues(
                        "vaultkeeper.vault.path=irgendwo",
                        "vaultkeeper.vault.ignored-folders=z_compendium,Vorlagen")
                .run(context -> assertThat(context.getBean(VaultProperties.class).ignoredFolders())
                        .containsExactlyInAnyOrder("z_compendium", "Vorlagen"));
    }
}