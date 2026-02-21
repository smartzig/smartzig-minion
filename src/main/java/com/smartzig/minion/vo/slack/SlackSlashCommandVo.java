package com.smartzig.minion.vo.slack;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Payload de Slash Command do Slack (inbound, application/x-www-form-urlencoded).
 * Valores vêm como form fields; pode ser montado a partir de MultiValueMap ou HttpServletRequest.
 */
@Schema(description = "Dados de um Slash Command (form-urlencoded)")
public record SlackSlashCommandVo(
    @Schema(description = "Token de verificação")
    String token,
    @Schema(description = "ID do time")
    String teamId,
    @Schema(description = "ID do canal")
    String channelId,
    @Schema(description = "ID do usuário")
    String userId,
    @Schema(description = "Nome do comando (ex: /plant)")
    String command,
    @Schema(description = "Texto após o comando")
    String text,
    @Schema(description = "URL de resposta (response_url)")
    String responseUrl,
    @Schema(description = "Trigger ID para modals")
    String triggerId
) {}
