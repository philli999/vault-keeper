package de.schoenrock.vaultkeeper.combat;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;

@Controller
class CombatMessagingController {

    private final CombatService service;

    CombatMessagingController(CombatService service) {
        this.service = service;
    }

    @MessageMapping("/combat")
    void handle(CombatCommand command) {
        service.apply(command);
    }

    @MessageExceptionHandler
    @SendToUser("/queue/errors")
    String onError(IllegalArgumentException e) {
        return e.getMessage();
    }
}

@Component
class CombatNotifier {

    private final SimpMessagingTemplate messaging;

    CombatNotifier(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    @EventListener
    void onCombatChanged(CombatChangedEvent event) {
        messaging.convertAndSend("/topic/combat", event.combat());
        //messaging.convertAndSend("/topic/combat/players", PlayerView.of(event.combat()));
    }
}
