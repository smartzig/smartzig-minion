package com.smartzig.minion.services;

/**
 * Processa interações do Slack (clique em botões, etc.).
 */
public interface SlackInteractionService {

    /**
     * Processa o payload de interação (block_actions) e responde com a frase do cenário.
     */
    void handleInteraction(String payloadJson);
}
