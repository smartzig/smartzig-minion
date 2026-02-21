package com.smartzig.minion.exceptions;

/**
 * Erro ao comunicar com a API/Webhook do Slack (rede, timeout, resposta não-ok).
 */
public class SlackClientException extends RuntimeException {

    private final String code;

    public SlackClientException(String code, String message) {
        super(message);
        this.code = code != null ? code : "SLACK_CLIENT_ERROR";
    }

    public SlackClientException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code != null ? code : "SLACK_CLIENT_ERROR";
    }

    public String getCode() {
        return code;
    }
}
