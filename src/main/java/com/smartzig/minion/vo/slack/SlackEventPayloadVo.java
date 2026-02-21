package com.smartzig.minion.vo.slack;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Payload do evento aninhado (Events API).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Evento recebido do Slack")
public record SlackEventPayloadVo(
    @Schema(description = "Tipo do evento (ex: message, app_mention)")
    String type,
    @JsonProperty("user")
    String user,
    @JsonProperty("channel")
    String channel,
    @JsonProperty("channel_type")
    String channelType,
    @JsonProperty("text")
    String text,
    @JsonProperty("ts")
    String ts,
    @JsonProperty("event_ts")
    String eventTs,
    @JsonProperty("team")
    String team,
    @JsonProperty("bot_id")
    String botId
) {}
