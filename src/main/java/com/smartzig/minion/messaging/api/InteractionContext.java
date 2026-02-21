package com.smartzig.minion.messaging.api;

/**
 * Contexto extraído do payload de interação do Slack (block_actions).
 * O gateway entrega isso ao resolver; o resolver não recebe o payload bruto.
 */
public record InteractionContext(
    String responseUrl,
    String actionId,
    String channelId,
    String messageTs,
    String userId
) {}
