package com.smartzig.minion.vo.slack;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Resposta da API Slack (chat.postMessage etc.)")
public record SlackApiResponseVo(
    @Schema(description = "Indica sucesso")
    boolean ok,
    @Schema(description = "Canal onde a mensagem foi enviada")
    String channel,
    @Schema(description = "Timestamp da mensagem")
    String ts,
    @Schema(description = "Código de erro (ex: channel_not_found)")
    String error
) {}
