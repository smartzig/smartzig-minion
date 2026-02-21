package com.smartzig.minion.config.activity;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO para deserializar atividade do JSON (snake_case).
 */
public record ActivityJsonDto(
        int id,
        String label,
        @JsonProperty("ds_type") String dsType,
        String cronjob,
        @JsonProperty("expiration_minutes") int expirationMinutes,
        @JsonProperty("channel_name") String channelName,
        @JsonProperty("id_answer_type") String idAnswerType,
        @JsonProperty("action_id_prefix") String actionIdPrefix,
        @JsonProperty("response_yes") String responseYes,
        @JsonProperty("response_no") String responseNo,
        @JsonProperty("response_postpone") String responsePostpone,
        @JsonProperty("ensure_channel") boolean ensureChannel,
        @JsonProperty("admin_email") String adminEmail
) {
    public ActivityJsonDto {
        if (label == null) label = "";
        if (dsType == null) dsType = "HOME";
        if (cronjob == null) cronjob = "";
        if (channelName == null) channelName = "";
        if (idAnswerType == null) idAnswerType = "YES_NO_POSTPONE";
        if (actionIdPrefix == null) actionIdPrefix = "";
        if (responseYes == null) responseYes = "";
        if (responseNo == null) responseNo = "";
        if (responsePostpone == null) responsePostpone = "";
        if (adminEmail == null) adminEmail = "";
    }
}
