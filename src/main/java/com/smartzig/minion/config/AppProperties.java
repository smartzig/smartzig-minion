package com.smartzig.minion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuração do app: URL pública e paths para Slack Inbound.
 * Tudo que muda entre ambientes (ex.: ngrok local) fica em properties.
 */
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** URL pública do app (ex.: https://xxx.ngrok-free.app). application-local.yml ou env. */
    private String publicBaseUrl = "";
    /** Path Event Subscriptions. Request URL = publicBaseUrl + path. */
    private String slackEventsPath = "/slack/events";
    /** Path Slash Commands. Request URL = publicBaseUrl + path. */
    private String slackCommandsPath = "/slack/commands";
    /** Path Interactivity (botões). Request URL = publicBaseUrl + path. */
    private String slackInteractionsPath = "/slack/interactions";

    public String getPublicBaseUrl() {
        return publicBaseUrl != null ? publicBaseUrl : "";
    }

    public void setPublicBaseUrl(String publicBaseUrl) {
        this.publicBaseUrl = publicBaseUrl;
    }

    public String getSlackEventsPath() {
        return slackEventsPath != null ? slackEventsPath : "/slack/events";
    }

    public void setSlackEventsPath(String slackEventsPath) {
        this.slackEventsPath = slackEventsPath;
    }

    public String getSlackCommandsPath() {
        return slackCommandsPath != null ? slackCommandsPath : "/slack/commands";
    }

    public void setSlackCommandsPath(String slackCommandsPath) {
        this.slackCommandsPath = slackCommandsPath;
    }

    public String getSlackInteractionsPath() {
        return slackInteractionsPath != null ? slackInteractionsPath : "/slack/interactions";
    }

    public void setSlackInteractionsPath(String slackInteractionsPath) {
        this.slackInteractionsPath = slackInteractionsPath;
    }

    /** URL completa Interactivity. Colar em Slack > Interactivity & Shortcuts. */
    public String getSlackInteractionsUrl() {
        String base = getPublicBaseUrl();
        if (base.isEmpty()) return "";
        return base.replaceAll("/$", "") + getSlackInteractionsPath();
    }

    public String getSlackEventsUrl() {
        String base = getPublicBaseUrl();
        if (base.isEmpty()) return "";
        return base.replaceAll("/$", "") + getSlackEventsPath();
    }

    public String getSlackCommandsUrl() {
        String base = getPublicBaseUrl();
        if (base.isEmpty()) return "";
        return base.replaceAll("/$", "") + getSlackCommandsPath();
    }
}
