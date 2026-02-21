package com.smartzig.minion.vo.slack;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

/**
 * Payload para Incoming Webhook do Slack (outbound).
 * text é obrigatório como fallback; blocks opcional.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Payload para envio via Incoming Webhook")
public record SlackWebhookPayloadVo(
    @Schema(description = "Texto da mensagem (fallback e acessibilidade)", requiredMode = Schema.RequiredMode.REQUIRED)
    String text,
    @Schema(description = "Blocos Block Kit (opcional)")
    List<Map<String, Object>> blocks,
    @Schema(description = "Anexos legados (opcional)")
    List<Map<String, Object>> attachments
) {
    public SlackWebhookPayloadVo {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("text is required");
        }
    }
}
