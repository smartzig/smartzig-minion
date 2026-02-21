package com.smartzig.minion.vo.activity;

import java.time.Instant;

/**
 * Resposta completa de uma atividade (CRUD).
 */
public record ActivityDefinitionResponseVo(
        Integer id,
        String label,
        String dsType,
        String cronjob,
        int expirationMinutes,
        String channelName,
        Long answerTypeId,
        String answerTypeCode,
        String actionIdPrefix,
        String responseYes,
        String responseNo,
        String responsePostpone,
        boolean ensureChannel,
        String adminEmail,
        Instant createdAt,
        Instant updatedAt
) {}
