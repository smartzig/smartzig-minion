package com.smartzig.minion.vo.activity;

import java.util.List;

/**
 * Request para criar/disparar run (POST /api/runs).
 * startImmediately = true (default): cria e dispara agora. false: cria como SCHEDULED para iniciar depois.
 */
public record ActivityRunRequestVo(
        Integer activityId,
        List<String> params,
        Boolean startImmediately
) {}
