package com.smartzig.minion.vo.activity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Request para criar ou atualizar atividade.
 */
public record ActivityDefinitionRequestVo(
        @NotBlank String label,
        @NotNull String dsType,
        String cronjob,
        @Positive int expirationMinutes,
        @NotBlank String channelName,
        @NotNull Long answerTypeId,
        @NotBlank String actionIdPrefix,
        String responseYes,
        String responseNo,
        String responsePostpone,
        boolean ensureChannel,
        String adminEmail
) {
    public ActivityDefinitionRequestVo {
        if (cronjob == null) cronjob = "";
        if (responseYes == null) responseYes = "";
        if (responseNo == null) responseNo = "";
        if (responsePostpone == null) responsePostpone = "";
        if (adminEmail == null) adminEmail = "";
        if (expirationMinutes <= 0) expirationMinutes = 60;
    }
}
