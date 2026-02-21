package com.smartzig.minion.domain.activity;

/**
 * Status de uma execução (run) de atividade.
 */
public enum RunStatus {
    /** Run criada mas ainda não enviada ao Slack. */
    SCHEDULED,
    RUNNING,
    WAITING_ANSWER,
    /** Run pausada (aguardando retomar). */
    PAUSED,
    COMPLETED,
    EXPIRED
}
