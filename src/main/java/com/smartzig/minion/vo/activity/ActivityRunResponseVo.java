package com.smartzig.minion.vo.activity;

import java.time.Instant;

/**
 * Resposta de uma execução (run) de atividade para listagem e detalhe.
 */
public record ActivityRunResponseVo(
        Long id,
        Integer activityId,
        String activityLabel,
        String status,
        String answer,
        String respondentUserId,
        String respondentEmail,
        Instant triggeredAt,
        Instant expiresAt,
        Instant createdAt,
        Instant updatedAt
) {}
