package com.smartzig.minion.activity.launch;

import com.smartzig.minion.config.SlackProperties;
import com.smartzig.minion.domain.activity.Activity;
import com.smartzig.minion.exceptions.SlackClientException;
import com.smartzig.minion.helpers.ActivityBlocksHelper;
import com.smartzig.minion.helpers.AskBlocksHelper;
import com.smartzig.minion.messaging.api.SendMessageCommand;
import com.smartzig.minion.messaging.api.SlackMessageGateway;
import com.smartzig.minion.repository.ActivityDefinitionSource;
import com.smartzig.minion.services.ActiveAskWaterTaskStore;
import com.smartzig.minion.services.ActivityLaunchService;
import com.smartzig.minion.services.SlackChannelService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Orquestra o launch de atividades no Slack: resolve canal, monta blocos, expira tarefa anterior (opcional),
 * envia via gateway e persiste o launch. Todo o domínio de "o que enviar" fica aqui; o gateway só envia.
 * <p>
 * Logging: exatamente um log por processo de launch/sendAsk (sucesso ou erro), ao final do tratamento.
 * Erros: todos os métodos podem lançar {@link com.smartzig.minion.exceptions.SlackClientException} com os códigos
 * {@code ACTIVITY_NOT_FOUND}, {@code SLACK_FLOW_UNKNOWN}, {@code SLACK_SEND_FAILED} (ver mensagem para detalhes).
 */
@Component
public class ActivityLaunchOrchestrator {

    private static final String EXPIRED_MESSAGE = "Pergunta substituída por nova solicitação.";
    private static final Logger log = LoggerFactory.getLogger(ActivityLaunchOrchestrator.class);

    private final SlackMessageGateway gateway;
    private final ActivityDefinitionSource activityDefinitionSource;
    private final SlackChannelService slackChannelService;
    private final ActiveAskWaterTaskStore activeAskWaterTaskStore;
    private final ActivityLaunchService activityLaunchService;
    private final SlackProperties slackProperties;

    public ActivityLaunchOrchestrator(SlackMessageGateway gateway,
                                     ActivityDefinitionSource activityDefinitionSource,
                                     SlackChannelService slackChannelService,
                                     ActiveAskWaterTaskStore activeAskWaterTaskStore,
                                     ActivityLaunchService activityLaunchService,
                                     SlackProperties slackProperties) {
        this.gateway = gateway;
        this.activityDefinitionSource = activityDefinitionSource;
        this.slackChannelService = slackChannelService;
        this.activeAskWaterTaskStore = activeAskWaterTaskStore;
        this.activityLaunchService = activityLaunchService;
        this.slackProperties = slackProperties;
    }

    /**
     * Lança uma atividade por id (activities.json): resolve canal, monta blocos, opcionalmente expira mensagem
     * anterior por taskId, envia e persiste o launch.
     *
     * @param activityId      id da atividade (activities.json)
     * @param channelOverride canal a usar em vez do definido na atividade; null para usar o da atividade
     * @param taskId          opcional; se informado e já existir tarefa com esse id, a mensagem anterior é expirada
     * @param params          parâmetros para o label (placeholders {0}, {1}, ...)
     * @param runId           opcional; se informado, o run é vinculado ao launch e atualizado para WAITING_ANSWER
     * @return resultado do envio (channelId, messageTs)
     * @throws com.smartzig.minion.exceptions.SlackClientException ACTIVITY_NOT_FOUND se atividade não existir,
     *                                                             SLACK_FLOW_UNKNOWN se blocos vazios,
     *                                                             SLACK_SEND_FAILED se o gateway falhar ao enviar
     */
    public SlackMessageGateway.SendMessageResult launchActivity(int activityId, String channelOverride, String taskId, Long runId, String... params) {
        Activity activity;
        try {
            activity = activityDefinitionSource.findById(activityId)
                    .orElseThrow(() -> new SlackClientException("ACTIVITY_NOT_FOUND", "Activity not found: " + activityId));
        } catch (SlackClientException e) {
            log.error("Launch failed: activityId={}, code={}, error={}", activityId, e.getCode(), e.getMessage());
            throw e;
        }

        String channelId = resolveChannelId(activity, channelOverride);
        expirePreviousMessageIfPresent(taskId);

        List<java.util.Map<String, Object>> blocksMaps = ActivityBlocksHelper.buildBlocks(activity, params);
        if (blocksMaps.isEmpty()) {
            log.error("Launch failed: activityId={}, code=SLACK_FLOW_UNKNOWN, error=Activity blocks empty", activityId);
            throw new SlackClientException("SLACK_FLOW_UNKNOWN", "Activity blocks empty for: " + activity.id());
        }
        String fallbackText = formatFallback(activity.label(), params);
        SendMessageCommand command = new SendMessageCommand(channelId, fallbackText, blocksMaps);
        SlackMessageGateway.SendMessageResult result = gateway.send(command);
        if (!result.ok()) {
            log.error("Launch failed: activityId={}, code=SLACK_SEND_FAILED, error={}", activityId, result.error());
            throw new SlackClientException("SLACK_SEND_FAILED", result.error() != null ? result.error() : "Send failed");
        }

        if (taskId != null && !taskId.isBlank() && result.channelId() != null && result.messageTs() != null) {
            activeAskWaterTaskStore.put(taskId, result.channelId(), result.messageTs());
        }
        activityLaunchService.recordLaunch(activity, result.channelId(), result.messageTs(), taskId, runId);
        log.info("Launch success: activityId={}, channelId={}, messageTs={}", activityId, result.channelId(), result.messageTs());
        return result;
    }

    /**
     * Envia pergunta de um fluxo (ask-flows ou fallback water/meeting_tomorrow) com botões.
     * Não persiste activity_launch; use para fluxos não definidos em activities.json.
     *
     * @throws com.smartzig.minion.exceptions.SlackClientException SLACK_FLOW_UNKNOWN se fluxo não configurado,
     *                                                             SLACK_SEND_FAILED se o gateway falhar ao enviar
     */
    public SlackMessageGateway.SendMessageResult sendAsk(String flowId, String channelId, String taskId, String... params) {
        expirePreviousMessageIfPresent(taskId);

        List<java.util.Map<String, Object>> blocks = AskBlocksHelper.buildBlocks(slackProperties, flowId, params);
        if (blocks.isEmpty()) {
            log.error("SendAsk failed: flowId={}, code=SLACK_FLOW_UNKNOWN, error=Unknown or unconfigured flow", flowId);
            throw new SlackClientException("SLACK_FLOW_UNKNOWN", "Unknown or unconfigured flow: " + flowId);
        }
        SlackProperties.AskFlowDef flow = slackProperties.getAskFlows() != null ? slackProperties.getAskFlows().get(flowId) : null;
        if (flow == null) {
            flow = defaultFlowDef(flowId);
        }
        String fallbackText = formatFallback(flow != null ? flow.getQuestionTemplate() : "", params);
        SendMessageCommand command = new SendMessageCommand(channelId, fallbackText, blocks);
        SlackMessageGateway.SendMessageResult result = gateway.send(command);
        if (!result.ok()) {
            log.error("SendAsk failed: flowId={}, code=SLACK_SEND_FAILED, error={}", flowId, result.error());
            throw new SlackClientException("SLACK_SEND_FAILED", result.error() != null ? result.error() : "Send failed");
        }

        if (taskId != null && !taskId.isBlank() && result.channelId() != null && result.messageTs() != null) {
            activeAskWaterTaskStore.put(taskId, result.channelId(), result.messageTs());
        }
        log.info("SendAsk success: flowId={}, channelId={}, messageTs={}", flowId, result.channelId(), result.messageTs());
        return result;
    }

    /**
     * Pergunta "regou a planta X?". Se existir atividade com actionIdPrefix "water", usa launch; senão sendAsk.
     */
    public SlackMessageGateway.SendMessageResult sendAskWater(String channelId, String plantName, String taskId) {
        Optional<Activity> activity = activityDefinitionSource.findByActionIdPrefix("water");
        if (activity.isPresent()) {
            return launchActivity(activity.get().id(), channelId, taskId, null, plantName != null ? plantName : "?");
        }
        return sendAsk("water", channelId, taskId, plantName != null ? plantName : "?");
    }

    /**
     * Garante o canal de meeting e envia a pergunta "marcou a reunião de amanhã?".
     */
    public SlackMessageGateway.SendMessageResult sendAskMeetingTomorrow(String taskId) {
        Optional<Activity> activity = activityDefinitionSource.findByActionIdPrefix("meeting");
        if (activity.isPresent()) {
            return launchActivity(activity.get().id(), null, taskId, null);
        }
        String channelName = slackProperties.getMeetingChannelName();
        String adminEmail = slackProperties.getAdminEmail();
        String channelId = slackChannelService.ensureChannelWithAdmin(channelName, adminEmail != null ? adminEmail : "");
        return sendAsk("meeting_tomorrow", channelId, taskId);
    }

    private String resolveChannelId(Activity activity, String channelOverride) {
        if (channelOverride != null && !channelOverride.isBlank()) {
            return channelOverride;
        }
        if (activity.ensureChannel()) {
            String adminEmail = activity.adminEmail() != null && !activity.adminEmail().isBlank()
                    ? activity.adminEmail() : (slackProperties.getAdminEmail() != null ? slackProperties.getAdminEmail() : "");
            return slackChannelService.ensureChannelWithAdmin(activity.channelName(), adminEmail);
        }
        return activity.channelName();
    }

    private void expirePreviousMessageIfPresent(String taskId) {
        if (taskId == null || taskId.isBlank()) return;
        activeAskWaterTaskStore.get(taskId).ifPresent(prev -> {
            try {
                gateway.updateMessage(prev.channel(), prev.ts(), EXPIRED_MESSAGE);
            } catch (Exception e) {
                log.debug("Could not expire previous ask for taskId {}: {}", taskId, e.getMessage());
            }
        });
    }

    private static SlackProperties.AskFlowDef defaultFlowDef(String flowId) {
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

    private static String formatFallback(String template, String... params) {
        if (template == null) return "";
        String s = template;
        if (params != null) {
            for (int i = 0; i < params.length; i++) {
                s = s.replace("{" + i + "}", params[i] != null ? params[i] : "");
            }
        }
        return s.replace("*", "").trim();
    }
}
