package com.smartzig.minion.vo.slack;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Resposta padronizada para envio de mensagem ao Slack.
 * Modelo único de response para todas as atividades (ex.: YES_NO_POSTPONE) e para mensagens simples.
 * Contrato estável para clientes replicáveis.
 */
@Schema(description = "Resposta do envio de mensagem ao Slack")
public record SendMessageResponseVo(
    @Schema(description = "Status: sent", example = "sent")
    String status,
    @Schema(description = "Identificador do canal (nome ou ID)", example = "water-plants")
    String channel,
    @Schema(description = "Timestamp da mensagem no Slack", example = "1771367603.471819")
    String ts,
    @Schema(description = "Via: api | webhook")
    String via
) {}
