package com.smartzig.minion.messaging.api;

import java.util.List;
import java.util.Map;

/**
 * Comando genérico para o gateway enviar uma mensagem ao Slack.
 * O módulo de atividades (ou outro chamador) monta o conteúdo; o gateway só envia.
 */
public record SendMessageCommand(
    String channelId,
    String fallbackText,
    List<Map<String, Object>> blocks,
    String threadTs
) {
    public SendMessageCommand(String channelId, String fallbackText, List<Map<String, Object>> blocks) {
        this(channelId, fallbackText, blocks, null);
    }
}
