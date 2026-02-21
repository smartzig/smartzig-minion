package com.smartzig.minion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Configuração Slack: API (bot token), webhooks, fluxos de pergunta (ask) e canal/admin para meeting.
 * Múltiplos canais via API com bot-token; webhooks opcionais por identificador.
 */
@Component
@ConfigurationProperties(prefix = "slack")
public class SlackProperties {

    private Api api = new Api();
    private Map<String, String> webhooks = new HashMap<>();
    /** Canal padrão (opcional); para referência ou uso futuro. */
    private String defaultChannel = "";
    /** E-mail do admin a ser adicionado como membro (e owner quando possível) do canal de meeting. */
    private String adminEmail = "";
    /** Nome do canal para o fluxo "reunião amanhã" (criado pelo bot se não existir). */
    private String meetingChannelName = "meeting-tomorrow";
    /** Fluxos de pergunta com botões Sim/Não/Postergar (water, meeting_tomorrow, etc.). */
    private Map<String, AskFlowDef> askFlows = new HashMap<>();

    public Api getApi() {
        return api;
    }

    public void setApi(Api api) {
        this.api = api;
    }

    public Map<String, String> getWebhooks() {
        return webhooks;
    }

    public void setWebhooks(Map<String, String> webhooks) {
        this.webhooks = webhooks != null ? webhooks : new HashMap<>();
    }

    public String getDefaultChannel() {
        return defaultChannel != null ? defaultChannel : "";
    }

    public void setDefaultChannel(String defaultChannel) {
        this.defaultChannel = defaultChannel;
    }

    public String getAdminEmail() {
        return adminEmail != null ? adminEmail : "";
    }

    public void setAdminEmail(String adminEmail) {
        this.adminEmail = adminEmail;
    }

    public String getMeetingChannelName() {
        return meetingChannelName != null ? meetingChannelName : "meeting-tomorrow";
    }

    public void setMeetingChannelName(String meetingChannelName) {
        this.meetingChannelName = meetingChannelName;
    }

    public Map<String, AskFlowDef> getAskFlows() {
        return askFlows != null ? askFlows : new HashMap<>();
    }

    public void setAskFlows(Map<String, AskFlowDef> askFlows) {
        this.askFlows = askFlows != null ? askFlows : new HashMap<>();
    }

    public static class Api {
        private String baseUrl = "https://slack.com/api";
        private String botToken = "";

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl != null ? baseUrl : "https://slack.com/api";
        }

        public String getBotToken() {
            return botToken;
        }

        public void setBotToken(String botToken) {
            this.botToken = botToken != null ? botToken : "";
        }
    }

    /**
     * Definição de um fluxo de pergunta com botões Sim, Não, Postergar.
     * questionTemplate: texto da pergunta; {0}, {1}... substituídos por params.
     * actionIdPrefix: prefixo dos action_id (water -> water_yes, water_no, water_postpone).
     */
    public static class AskFlowDef {
        private String questionTemplate = "";
        private String responseYes = "";
        private String responseNo = "";
        private String responsePostpone = "";
        private String actionIdPrefix = "";

        public String getQuestionTemplate() {
            return questionTemplate != null ? questionTemplate : "";
        }

        public void setQuestionTemplate(String questionTemplate) {
            this.questionTemplate = questionTemplate;
        }

        public String getResponseYes() {
            return responseYes != null ? responseYes : "";
        }

        public void setResponseYes(String responseYes) {
            this.responseYes = responseYes;
        }

        public String getResponseNo() {
            return responseNo != null ? responseNo : "";
        }

        public void setResponseNo(String responseNo) {
            this.responseNo = responseNo;
        }

        public String getResponsePostpone() {
            return responsePostpone != null ? responsePostpone : "";
        }

        public void setResponsePostpone(String responsePostpone) {
            this.responsePostpone = responsePostpone;
        }

        public String getActionIdPrefix() {
            return actionIdPrefix != null ? actionIdPrefix : "";
        }

        public void setActionIdPrefix(String actionIdPrefix) {
            this.actionIdPrefix = actionIdPrefix;
        }
    }
}
