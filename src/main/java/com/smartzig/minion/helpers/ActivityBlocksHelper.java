package com.smartzig.minion.helpers;

import com.smartzig.minion.domain.activity.Activity;

import java.util.List;
import java.util.Map;

/**
 * Monta blocos Block Kit a partir de uma Activity (label + botões Sim, Não, Postergar).
 */
public final class ActivityBlocksHelper {

    private static final String TYPE_SECTION = "section";
    private static final String TYPE_ACTIONS = "actions";
    private static final String TYPE_BUTTON = "button";
    private static final String TYPE_MRKDWN = "mrkdwn";
    private static final String TYPE_PLAIN_TEXT = "plain_text";
    private static final String KEY_TYPE = "type";
    private static final String KEY_TEXT = "text";
    private static final String KEY_ELEMENTS = "elements";
    private static final String KEY_ACTION_ID = "action_id";
    private static final String KEY_VALUE = "value";

    private ActivityBlocksHelper() {
    }

    /**
     * Blocos para a pergunta da atividade, com placeholders {0}, {1}... substituídos por params.
     */
    public static List<Map<String, Object>> buildBlocks(Activity activity, String... params) {
        if (activity == null || activity.actionIdPrefix() == null || activity.actionIdPrefix().isBlank()) {
            return List.of();
        }
        String messageText = formatTemplate(activity.label(), params);
        String prefix = activity.actionIdPrefix();
        String value = (params != null && params.length > 0 && params[0] != null && !params[0].isBlank())
                ? params[0] : prefix;

        Map<String, Object> section = Map.of(
                KEY_TYPE, TYPE_SECTION,
                KEY_TEXT, Map.of(KEY_TYPE, TYPE_MRKDWN, KEY_TEXT, messageText)
        );

        Map<String, Object> buttonYes = Map.of(
                KEY_TYPE, TYPE_BUTTON,
                KEY_TEXT, Map.of(KEY_TYPE, TYPE_PLAIN_TEXT, KEY_TEXT, "Sim"),
                KEY_ACTION_ID, prefix + "_yes",
                KEY_VALUE, value
        );
        Map<String, Object> buttonNo = Map.of(
                KEY_TYPE, TYPE_BUTTON,
                KEY_TEXT, Map.of(KEY_TYPE, TYPE_PLAIN_TEXT, KEY_TEXT, "Não"),
                KEY_ACTION_ID, prefix + "_no",
                KEY_VALUE, value
        );
        Map<String, Object> buttonPostpone = Map.of(
                KEY_TYPE, TYPE_BUTTON,
                KEY_TEXT, Map.of(KEY_TYPE, TYPE_PLAIN_TEXT, KEY_TEXT, "Postergar"),
                KEY_ACTION_ID, prefix + "_postpone",
                KEY_VALUE, value
        );

        Map<String, Object> actions = Map.of(
                KEY_TYPE, TYPE_ACTIONS,
                KEY_ELEMENTS, List.of(buttonYes, buttonNo, buttonPostpone)
        );

        return List.of(section, actions);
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
