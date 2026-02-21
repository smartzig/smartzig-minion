package com.smartzig.minion.controllers;

import com.smartzig.minion.activity.launch.ActivityLaunchOrchestrator;
import com.smartzig.minion.config.SlackProperties;
import com.smartzig.minion.exceptions.SlackNotConfiguredException;
import com.smartzig.minion.vo.slack.ActivityLaunchRequestVo;
import com.smartzig.minion.vo.slack.SendMessageResponseVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/**
 * Endpoints de fluxos de pergunta que criam/garantem o canal (ex.: meeting-tomorrow).
 */
@RestController
@RequestMapping("/api/slack")
@Tag(name = "Slack Ask Flows", description = "Perguntas com botões (canal criado/garantido pelo bot)")
public class SlackAskController {

    private final ActivityLaunchOrchestrator activityLaunchOrchestrator;
    private final SlackProperties slackProperties;

    public SlackAskController(ActivityLaunchOrchestrator activityLaunchOrchestrator, SlackProperties slackProperties) {
        this.activityLaunchOrchestrator = activityLaunchOrchestrator;
        this.slackProperties = slackProperties;
    }

    @PostMapping("/messages/ask-meeting-tomorrow")
    @Operation(
            summary = "Perguntar se marcou a reunião de amanhã",
            description = "Request YES_NO_POSTPONE (taskId opcional; params vazio). Garante o canal e envia a pergunta com botões Sim, Não, Postergar."
    )
    public ResponseEntity<SendMessageResponseVo> askMeetingTomorrow(
            @Valid @RequestBody(required = false) ActivityLaunchRequestVo request) {

        String token = slackProperties.getApi().getBotToken();
        if (token == null || token.isBlank()) {
            throw new SlackNotConfiguredException(
                    "SLACK_NOT_CONFIGURED",
                    "ask-meeting-tomorrow requires SLACK_BOT_TOKEN and scopes channels:manage, users:read.email. See docs/SLACK_SETUP.md"
            );
        }

        String taskId = request != null ? request.taskId() : null;
        var result = activityLaunchOrchestrator.sendAskMeetingTomorrow(taskId);
        return ResponseEntity.ok(new SendMessageResponseVo(
                "sent",
                result.channelId() != null ? result.channelId() : slackProperties.getMeetingChannelName(),
                result.messageTs(),
                "api"
        ));
    }
}
