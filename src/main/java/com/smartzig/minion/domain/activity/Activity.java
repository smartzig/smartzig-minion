package com.smartzig.minion.domain.activity;

/**
 * Definição de uma atividade (pergunta com botões).
 * Carregada de JSON (ou futuramente de base de dados).
 */
public record Activity(
        int id,
        String label,
        DsType dsType,
        String cronjob,
        int expirationMinutes,
        String channelName,
        AnswerType idAnswerType,
        String actionIdPrefix,
        String responseYes,
        String responseNo,
        String responsePostpone,
        boolean ensureChannel,
        String adminEmail
) {
    public Activity {
        if (label == null) label = "";
        if (cronjob == null) cronjob = "";
        if (channelName == null) channelName = "";
        if (actionIdPrefix == null) actionIdPrefix = "";
        if (responseYes == null) responseYes = "";
        if (responseNo == null) responseNo = "";
        if (responsePostpone == null) responsePostpone = "";
        if (adminEmail == null) adminEmail = "";
    }
}
