package com.smartzig.minion.controllers;

import com.smartzig.minion.services.SlackEventService;
import com.smartzig.minion.services.SlackInteractionService;
import com.smartzig.minion.vo.slack.SlackEventEnvelopeVo;
import com.smartzig.minion.vo.slack.SlackSlashCommandVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Recebe eventos e slash commands do Slack (inbound).
 */
@RestController
@RequestMapping("/slack")
@Tag(name = "Slack Inbound", description = "Eventos e comandos recebidos do Slack")
public class SlackWebhookController {

    private static final Logger log = LoggerFactory.getLogger(SlackWebhookController.class);
    private final SlackEventService slackEventService;
    private final SlackInteractionService slackInteractionService;
    private final Executor asyncExecutor;

    public SlackWebhookController(SlackEventService slackEventService, SlackInteractionService slackInteractionService,
                                 Executor asyncExecutor) {
        this.slackEventService = slackEventService;
        this.slackInteractionService = slackInteractionService;
        this.asyncExecutor = asyncExecutor;
    }

    @PostMapping(value = "/events", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Events API", description = "Recebe eventos do Slack (url_verification e event_callback)")
    public ResponseEntity<Map<String, String>> handleEvents(@RequestBody SlackEventEnvelopeVo envelope) {
        if (envelope == null) {
            return ResponseEntity.badRequest().build();
        }
        if ("url_verification".equals(envelope.type()) && envelope.challenge() != null) {
            return ResponseEntity.ok(Map.of("challenge", envelope.challenge()));
        }
        if ("event_callback".equals(envelope.type()) && envelope.event() != null) {
            slackEventService.handleEvent(envelope);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.ok().build();
    }

    @PostMapping(value = "/commands", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @Operation(summary = "Slash commands", description = "Recebe slash commands (form-urlencoded)")
    public ResponseEntity<String> handleSlashCommand(
            @RequestParam(required = false) String token,
            @RequestParam(required = false) String team_id,
            @RequestParam(required = false) String channel_id,
            @RequestParam(required = false) String user_id,
            @RequestParam(required = false) String command,
            @RequestParam(required = false) String text,
            @RequestParam(required = false) String response_url,
            @RequestParam(required = false) String trigger_id) {
        SlackSlashCommandVo cmd = new SlackSlashCommandVo(
                token, team_id, channel_id, user_id, command, text, response_url, trigger_id
        );
        slackEventService.handleSlashCommand(cmd);
        return ResponseEntity.ok().build();
    }

    @GetMapping(value = "/interactions")
    @Operation(summary = "Interações (verificação)", description = "GET retorna 405; use para testar se a URL pública está acessível (curl https://slack.smarzig.com/slack/interactions).")
    public ResponseEntity<String> handleInteractionGet() {
        return ResponseEntity.status(405).body("Method Not Allowed. Slack sends POST with form-urlencoded payload.");
    }

    @PostMapping(value = "/interactions", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @Operation(summary = "Interações (botões)", description = "Recebe cliques em botões (block_actions). Responde 200 OK em até 3s; processa e envia frase ao Slack em background.")
    public ResponseEntity<Void> handleInteraction(@RequestParam(name = "payload", required = false) String payload) {
        boolean hasPayload = payload != null && !payload.isBlank();
        log.info("Slack interaction received: payload present={}, length={}", hasPayload, hasPayload ? payload.length() : 0);
        if (hasPayload) {
            String payloadCopy = payload;
            CompletableFuture.runAsync(() -> slackInteractionService.handleInteraction(payloadCopy), asyncExecutor);
        }
        return ResponseEntity.ok().build();
    }
}
