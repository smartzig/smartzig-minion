package com.smartzig.minion.controllers;

import com.smartzig.minion.activity.launch.ActivityLaunchOrchestrator;
import com.smartzig.minion.config.SlackProperties;
import com.smartzig.minion.exceptions.SlackNotConfiguredException;
import com.smartzig.minion.services.SlackNotificationService;
import com.smartzig.minion.vo.slack.ActivityLaunchRequestVo;
import com.smartzig.minion.vo.slack.SlackApiMessageRequestVo;
import com.smartzig.minion.vo.slack.SlackApiResponseVo;
import com.smartzig.minion.vo.slack.SendMessageRequestVo;
import com.smartzig.minion.vo.slack.SendMessageResponseVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/**
 * Envio de mensagens para canais Slack.
 * Canal e informações cruciais ficam no path para clientes replicáveis.
 */
@RestController
@RequestMapping("/api/slack/channels")
@Tag(name = "Slack Channels", description = "Enviar mensagens por canal (canal no path)")
public class SlackSendController {

    private final SlackNotificationService slackNotificationService;
    private final ActivityLaunchOrchestrator activityLaunchOrchestrator;
    private final SlackProperties slackProperties;

    public SlackSendController(SlackNotificationService slackNotificationService,
                               ActivityLaunchOrchestrator activityLaunchOrchestrator,
                               SlackProperties slackProperties) {
        this.slackNotificationService = slackNotificationService;
        this.activityLaunchOrchestrator = activityLaunchOrchestrator;
        this.slackProperties = slackProperties;
    }

    @PostMapping("/{channel}/messages")
    @Operation(
            summary = "Enviar mensagem ao canal",
            description = "Envia texto ao canal indicado no path. Use nome do canal (ex: water-plants) ou ID. Webhook por chave ou API (bot)."
    )
    public ResponseEntity<SendMessageResponseVo> sendMessage(
            @Parameter(description = "Nome ou ID do canal", required = true, example = "water-plants")
            @PathVariable String channel,
            @Valid @RequestBody SendMessageRequestVo request) {

        if (channel == null || channel.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        String text = request.text();
        String threadTs = request.threadTs();

        if (slackProperties.getWebhooks().containsKey(channel)) {
            slackNotificationService.sendTextToWebhook(channel, text);
            return ResponseEntity.ok(new SendMessageResponseVo("sent", channel, null, "webhook"));
        }

        String token = slackProperties.getApi().getBotToken();
        if (token != null && !token.isBlank()) {
            SlackApiMessageRequestVo apiRequest = new SlackApiMessageRequestVo(
                    channel,
                    text,
                    null,
                    threadTs,
                    null, null, null, null, null
            );
            SlackApiResponseVo response = slackNotificationService.sendToChannel(apiRequest);
            return ResponseEntity.ok(new SendMessageResponseVo(
                    "sent",
                    response.channel() != null ? response.channel() : channel,
                    response.ts(),
                    "api"
            ));
        }

        throw new SlackNotConfiguredException(
                "SLACK_NOT_CONFIGURED",
                "Configure slack.webhooks." + channel + " or SLACK_BOT_TOKEN (and invite bot to #" + channel + "). See docs/SLACK_SETUP.md"
        );
    }

    @PostMapping("/{channel}/messages/ask-water")
    @Operation(
            summary = "Perguntar se regou a planta (com botões Sim, Não, Postergar)",
            description = "Envia mensagem com botões (request YES_NO_POSTPONE). params[0] = nome da planta. taskId expira a tarefa anterior com o mesmo id."
    )
    public ResponseEntity<SendMessageResponseVo> askWater(
            @Parameter(description = "Nome ou ID do canal", required = true, example = "water-plants")
            @PathVariable String channel,
            @Valid @RequestBody(required = false) ActivityLaunchRequestVo request) {

        if (channel == null || channel.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        String token = slackProperties.getApi().getBotToken();
        if (token == null || token.isBlank()) {
            throw new SlackNotConfiguredException(
                    "SLACK_NOT_CONFIGURED",
                    "ask-water requires SLACK_BOT_TOKEN (Block Kit com botões). See docs/SLACK_SETUP.md"
            );
        }

        String plantName = request != null ? request.firstParam() : null;
        String taskId = request != null ? request.taskId() : null;
        var result = activityLaunchOrchestrator.sendAskWater(
                channel,
                plantName != null ? plantName : "?",
                taskId
        );
        return ResponseEntity.ok(new SendMessageResponseVo(
                "sent",
                result.channelId() != null ? result.channelId() : channel,
                result.messageTs(),
                "api"
        ));
    }
}
