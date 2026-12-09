package de.schoenrock.vaultkeeper.live;

import de.schoenrock.vaultkeeper.vault.VaultChangedEvent;
import de.schoenrock.vaultkeeper.vault.VaultLoadedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
class VaultChangeNotifier {

    private final SimpMessagingTemplate messaging;

    VaultChangeNotifier(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @EventListener
    @Order(2)
    void onVaultChanged(VaultChangedEvent event) {
        messaging.convertAndSend("/topic/vault",
                new VaultChangeMessage(event.upserted(), event.removed(), false));
    }

    @EventListener
    @Order(2)
    void onVaultLoaded(VaultLoadedEvent event) {
        messaging.convertAndSend("/topic/vault", new VaultChangeMessage(Set.of(), Set.of(), true));
    }
}
