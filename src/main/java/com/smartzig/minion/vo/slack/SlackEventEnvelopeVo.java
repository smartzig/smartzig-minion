package com.smartzig.minion.vo.slack;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Envelope genérico do Slack Events API (inbound).
 * url_verification: type + challenge.
 * event_callback: type + event (objeto aninhado).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Envelope do Events API (url_verification ou event_callback)")
public record SlackEventEnvelopeVo(
    @Schema(description = "Tipo: url_verification | event_callback")
    String type,
    @Schema(description = "Challenge para URL verification")
    String challenge,
    @Schema(description = "Token de verificação legado")
    String token,
    @Schema(description = "Team ID")
    @JsonProperty("team_id")
    String teamId,
    @Schema(description = "Evento aninhado (event_callback)")
    SlackEventPayloadVo event
) {}
