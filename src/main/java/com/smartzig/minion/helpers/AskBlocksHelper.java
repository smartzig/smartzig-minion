package com.smartzig.minion.helpers;

import com.smartzig.minion.config.SlackProperties;

import java.util.List;
import java.util.Map;

/**
 * Monta blocos Block Kit para fluxos de pergunta com botões Sim, Não, Postergar.
 * Reutilizável: cada fluxo é definido em slack.ask-flows (water, meeting_tomorrow, etc.).
 */
public final class AskBlocksHelper {

    private AskBlocksHelper() {
    }

    /**
     * Blocos para uma pergunta do fluxo indicado, com placeholders {0}, {1}... substituídos por params.
     *
     * @param flowId id do fluxo em slack.ask-flows (ex.: water, meeting_tomorrow)
     * @param params valores para substituir no questionTemplate (ex.: plantName para water)
     * @return lista de blocos (section + actions) ou lista vazia se fluxo não configurado
     */
    public static List<Map<String, Object>> buildBlocks(SlackProperties slackProperties, String flowId, String... params) {
        SlackProperties.AskFlowDef flow = flowProperties(slackProperties, flowId);
        if (flow == null || flow.getActionIdPrefix().isBlank()) {
            flow = defaultFlow(flowId);
        }
        if (flow == null) {
            return List.of();
        }
        String messageText = formatTemplate(flow.getQuestionTemplate(), params);
        String prefix = flow.getActionIdPrefix();
        String value = (params != null && params.length > 0 && params[0] != null && !params[0].isBlank())
                ? params[0] : prefix;

        Map<String, Object> section = Map.of(
                "type", "section",
                "text", Map.of(
                        "type", "mrkdwn",
                        "text", messageText
                )
        );

        Map<String, Object> buttonYes = Map.of(
                "type", "button",
                "text", Map.of("type", "plain_text", "text", "Sim"),
                "action_id", prefix + "_yes",
                "value", value
        );
        Map<String, Object> buttonNo = Map.of(
                "type", "button",
                "text", Map.of("type", "plain_text", "text", "Não"),
                "action_id", prefix + "_no",
                "value", value
        );
        Map<String, Object> buttonPostpone = Map.of(
                "type", "button",
                "text", Map.of("type", "plain_text", "text", "Postergar"),
                "action_id", prefix + "_postpone",
                "value", value
        );

        Map<String, Object> actions = Map.of(
                "type", "actions",
                "elements", List.of(buttonYes, buttonNo, buttonPostpone)
        );

        return List.of(section, actions);
    }

    private static SlackProperties.AskFlowDef flowProperties(SlackProperties slackProperties, String flowId) {
        if (slackProperties == null || flowId == null || flowId.isBlank()) {
            return null;
        }
        return slackProperties.getAskFlows().get(flowId);
    }

    /** Fallback quando o fluxo não está na config (ex.: testes). */
    private static SlackProperties.AskFlowDef defaultFlow(String flowId) {
        if ("water".equals(flowId)) {
            SlackProperties.AskFlowDef d = new SlackProperties.AskFlowDef();
            d.setQuestionTemplate("Você regou a planta *{0}*?");
            d.setActionIdPrefix("water");
            return d;
        }
        if ("meeting_tomorrow".equals(flowId)) {
            SlackProperties.AskFlowDef d = new SlackProperties.AskFlowDef();
            d.setQuestionTemplate("Você marcou a reunião de amanhã?");
            d.setActionIdPrefix("meeting");
            return d;
        }
        return null;
    }

    private static String formatTemplate(String template, String... params) {
        if (template == null) return "";
        if (params == null) return template;
        String s = template;
        for (int i = 0; i < params.length; i++) {
            s = s.replace("{" + i + "}", params[i] != null ? params[i] : "");
        }
        return s;
    }
}
