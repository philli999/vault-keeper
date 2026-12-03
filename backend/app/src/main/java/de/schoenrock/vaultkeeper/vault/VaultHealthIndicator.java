package de.schoenrock.vaultkeeper.vault;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Meldet, ob der Vault geladen ist, und zeigt Anzahl der Notizen, Warnungen und Fehler.
 * <p>
 * Fehler in einzelnen Notizen führen bewusst nicht zu {@code DOWN}: Die Anwendung bleibt
 * nutzbar, und eine kaputte Notiz soll sie nicht für einen Load Balancer unerreichbar machen.
 * {@code DOWN} bedeutet nur, dass noch kein Vault geladen ist.
 */
@Component
public class VaultHealthIndicator implements HealthIndicator {

    private final VaultService service;

    public VaultHealthIndicator(VaultService service) {
        this.service = service;
    }

    @Override
    public Health health() {
        return service.snapshot()
                .map(snapshot -> Health.up()
                        .withDetail("notes", snapshot.notes().size())
                        .withDetail("warnings", snapshot.warnings())
                        .withDetail("errors", snapshot.errors())
                        .withDetail("loadedAt", snapshot.loadedAt())
                        .build())
                .orElseGet(() -> Health.down()
                        .withDetail("reason", "Vault ist noch nicht geladen")
                        .build());
    }
}