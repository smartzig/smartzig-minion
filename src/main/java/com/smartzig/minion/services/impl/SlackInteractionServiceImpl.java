package com.smartzig.minion.services.impl;

import com.smartzig.minion.messaging.api.SlackMessageGateway;
import com.smartzig.minion.services.SlackInteractionService;
import org.springframework.stereotype.Service;

/**
 * Fachada para interações Slack: delega ao gateway (módulo messaging).
 * Toda a lógica de "qual frase responder" e persistência está no módulo de atividades (InteractionResponseResolver).
 */
@Service
public class SlackInteractionServiceImpl implements SlackInteractionService {

    private final SlackMessageGateway gateway;

    public SlackInteractionServiceImpl(SlackMessageGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public void handleInteraction(String payloadJson) {
        if (payloadJson == null || payloadJson.isBlank()) return;
        gateway.handleInteraction(payloadJson);
    }
}

