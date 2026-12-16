package de.schoenrock.vaultkeeper.combat;

import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.annotation.SendToUser;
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

    @MessageMapping("/combat/undo")
    void undo() {
        service.undo();
    }
}

