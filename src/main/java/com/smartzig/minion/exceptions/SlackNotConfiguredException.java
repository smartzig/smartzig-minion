package com.smartzig.minion.exceptions;

/**
 * Slack não configurado (token ou webhook ausente para o canal).
 */
public class SlackNotConfiguredException extends RuntimeException {

    private final String code;

    public SlackNotConfiguredException(String code, String message) {
        super(message);
        this.code = code != null ? code : "SLACK_NOT_CONFIGURED";
    }

    public String getCode() {
        return code;
    }
}
