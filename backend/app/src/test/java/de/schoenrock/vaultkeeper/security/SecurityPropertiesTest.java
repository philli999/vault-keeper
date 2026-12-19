package de.schoenrock.vaultkeeper.security;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityPropertiesTest {

    private static final String HASH = "$2y$10$" + "a".repeat(53);   // 60 Zeichen wie ein echter BCrypt-Hash

    @EnableConfigurationProperties(SecurityProperties.class)
    static class Config {
    }

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(Config.class)
            .withPropertyValues("vaultkeeper.security.dm-username=dm");

    @Test
    void akzeptiertKlartextFuerDieEntwicklung() {
        runner.withPropertyValues("vaultkeeper.security.dm-password={noop}dm")
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void akzeptiertVollstaendigenBcryptHash() {
        runner.withPropertyValues("vaultkeeper.security.dm-password={bcrypt}" + HASH)
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void lehntVerstuemmeltenBcryptHashAb() {
        // So kam der Hash auf dem Server an: ein Stück nach $10 fehlte
        runner.withPropertyValues("vaultkeeper.security.dm-password={bcrypt}$2y$10/abc")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context).getFailure().rootCause().hasMessageContaining("60 Zeichen");
                });
    }

    @Test
    void lehntPasswortOhnePraefixAb() {
        runner.withPropertyValues("vaultkeeper.security.dm-password=" + HASH)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context).getFailure().rootCause().hasMessageContaining("Präfix");
                });
    }

    @Test
    void lehntPasswortInAnfuehrungszeichenAb() {
        // So kam es an, als der Wert in Portainer in einfachen Anführungszeichen stand
        runner.withPropertyValues("vaultkeeper.security.dm-password='{bcrypt}" + HASH + "'")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void lehntFehlendesPasswortAb() {
        runner.run(context -> assertThat(context).hasFailed());
    }
}
