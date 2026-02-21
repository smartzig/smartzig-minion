package com.smartzig.minion.messaging.api;

/**
 * Resposta que o resolver devolve para o gateway enviar ao Slack (response_url).
 */
public record InteractionResponse(
    String text,
    boolean replaceOriginal
) {
    public static InteractionResponse replaceWith(String text) {
        return new InteractionResponse(text, true);
    }
}
