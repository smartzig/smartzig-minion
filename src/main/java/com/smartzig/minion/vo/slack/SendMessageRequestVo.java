package com.smartzig.minion.vo.slack;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request para enviar uma mensagem a um canal (canal no path).
 */
@Schema(description = "Corpo do envio de mensagem para o Slack")
public record SendMessageRequestVo(
    @NotNull
    @NotBlank(message = "text is required")
    @Schema(description = "Texto da mensagem", requiredMode = Schema.RequiredMode.REQUIRED, example = "Hello from Minion!")
    String text,
    @Schema(description = "Timestamp do thread para responder (opcional)")
    String threadTs
) {
    public SendMessageRequestVo(String text) {
        this(text, null);
    }
}
