package de.schoenrock.vaultkeeper.combat;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
class CombatNotifier {

    private final SimpMessagingTemplate messaging;

    CombatNotifier(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @EventListener
    void onCombatChanged(CombatChangedEvent event) {
        messaging.convertAndSend("/topic/combat", event.combat());
        messaging.convertAndSend("/topic/combat/players", PlayerView.of(event.combat()));
    }
}
