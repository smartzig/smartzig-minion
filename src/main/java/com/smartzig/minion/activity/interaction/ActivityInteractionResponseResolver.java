package com.smartzig.minion.activity.interaction;

import com.smartzig.minion.config.SlackProperties;
import com.smartzig.minion.domain.activity.Activity;
import com.smartzig.minion.domain.activity.Answer;
import com.smartzig.minion.messaging.api.InteractionContext;
import com.smartzig.minion.messaging.api.InteractionResponse;
import com.smartzig.minion.messaging.api.InteractionResponseResolver;
import com.smartzig.minion.repository.ActivityDefinitionSource;
import com.smartzig.minion.services.ActivityLaunchService;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolve a resposta a uma interação Slack (clique em botão) a partir das definições de atividade
 * e dos fluxos de ask (config). Efeito colateral: persiste recordAnswer.
 * Novos casos = novos registros em activities.json ou ask-flows; nenhuma alteração aqui.
 */
@Component
public class ActivityInteractionResponseResolver implements InteractionResponseResolver {

    private final ActivityDefinitionSource activityDefinitionSource;
    private final ActivityLaunchService activityLaunchService;
    private final Map<String, SlackProperties.AskFlowDef> phraseByPrefix;

    public ActivityInteractionResponseResolver(ActivityDefinitionSource activityDefinitionSource,
                                               ActivityLaunchService activityLaunchService,
                                               SlackProperties slackProperties) {
        this.activityDefinitionSource = activityDefinitionSource;
        this.activityLaunchService = activityLaunchService;
        this.phraseByPrefix = buildPhraseByPrefix(slackProperties != null ? slackProperties.getAskFlows() : null);
    }

    private static Map<String, SlackProperties.AskFlowDef> buildPhraseByPrefix(Map<String, SlackProperties.AskFlowDef> askFlows) {
        Map<String, SlackProperties.AskFlowDef> map = new ConcurrentHashMap<>();
        if (askFlows != null) {
            for (SlackProperties.AskFlowDef flow : askFlows.values()) {
                String prefix = flow != null ? flow.getActionIdPrefix() : null;
                if (prefix != null && !prefix.isBlank()) map.put(prefix, flow);
            }
        }
        return map;
    }

    @Override
    public Optional<InteractionResponse> resolve(InteractionContext context) {
        if (context == null || context.actionId() == null) return Optional.empty();
        String phrase = phraseForAction(context.actionId());
        if (phrase == null) return Optional.empty();

        if (context.channelId() != null && context.messageTs() != null && context.userId() != null) {
            Answer answer = actionIdToAnswer(context.actionId());
            if (answer != null) {
                activityLaunchService.recordAnswer(context.channelId(), context.messageTs(), context.userId(), answer);
            }
        }

        return Optional.of(InteractionResponse.replaceWith(phrase));
    }

    private String phraseForAction(String actionId) {
        int lastUnderscore = actionId.lastIndexOf('_');
        String prefix = lastUnderscore > 0 ? actionId.substring(0, lastUnderscore) : null;
        Optional<Activity> activityOpt = prefix != null && !prefix.isBlank()
                ? activityDefinitionSource.findByActionIdPrefix(prefix)
                : Optional.empty();
        if (activityOpt.isPresent()) {
            Activity a = activityOpt.get();
            if (actionId.endsWith("_yes")) return a.responseYes();
            if (actionId.endsWith("_no")) return a.responseNo();
            if (actionId.endsWith("_postpone")) return a.responsePostpone();
        }
        SlackProperties.AskFlowDef flow = prefix != null ? phraseByPrefix.get(prefix) : null;
        if (flow != null && actionId.startsWith(prefix + "_")) {
            String suffix = actionId.substring(prefix.length());
            return switch (suffix) {
                case "_yes" -> flow.getResponseYes();
                case "_no" -> flow.getResponseNo();
                case "_postpone" -> flow.getResponsePostpone();
                default -> null;
            };
        }
        return fallbackPhrase(actionId);
    }

    private static Answer actionIdToAnswer(String actionId) {
        if (actionId == null) return null;
        if (actionId.endsWith("_yes")) return Answer.YES;
        if (actionId.endsWith("_no")) return Answer.NO;
        if (actionId.endsWith("_postpone")) return Answer.POSTPONE;
        return null;
    }

    private static String fallbackPhrase(String actionId) {
        if (actionId == null) return null;
        return switch (actionId) {
            case "water_yes" -> "Ótimo! Plantinha agradece.";
            case "water_no" -> "Tudo bem, não esqueça de regar depois!";
            case "water_postpone" -> "Beleza, te lembro mais tarde.";
            case "meeting_yes" -> "Ótimo!";
            case "meeting_no" -> "Tudo bem, marca quando puder.";
            case "meeting_postpone" -> "Beleza, te lembro mais tarde.";
            default -> null;
        };
    }
}
