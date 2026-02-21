package com.smartzig.minion.vo.slack;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

/**
 * Payload para Slack API chat.postMessage (outbound, múltiplos canais).
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Schema(description = "Payload para chat.postMessage")
public record SlackApiMessageRequestVo(
    @Schema(description = "ID ou nome do canal", requiredMode = Schema.RequiredMode.REQUIRED)
    String channel,
    @Schema(description = "Texto da mensagem (fallback)", requiredMode = Schema.RequiredMode.REQUIRED)
    String text,
    @Schema(description = "Blocos Block Kit")
    List<Map<String, Object>> blocks,
    @Schema(description = "Timestamp do thread para responder")
    String threadTs,
    @Schema(description = "Parse: none | full")
    String parse,
    @Schema(description = "Linkar nomes de canal e usuário")
    Boolean linkNames,
    @Schema(description = "Desfazer links (unfurl)")
    Boolean unfurlLinks,
    @Schema(description = "Desfazer mídia")
    Boolean unfurlMedia,
    @Schema(description = "Usar markdown no texto")
    Boolean mrkdwn
) {
    public SlackApiMessageRequestVo {
        if (channel == null || channel.isBlank()) {
            throw new IllegalArgumentException("channel is required");
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("text is required");
        }
    }
}
