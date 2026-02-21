package com.smartzig.minion.controllers;

import com.smartzig.minion.config.SlackProperties;
import com.smartzig.minion.exceptions.SlackNotConfiguredException;
import com.smartzig.minion.rest.SlackClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Endpoint de teste para listar usuários do workspace (útil para conferir e-mail do admin).
 */
@RestController
@RequestMapping("/api/slack")
@Tag(name = "Slack Users", description = "Listar usuários (teste/config)")
public class SlackUsersController {

    private final SlackClient slackClient;
    private final SlackProperties slackProperties;

    public SlackUsersController(SlackClient slackClient, SlackProperties slackProperties) {
        this.slackClient = slackClient;
        this.slackProperties = slackProperties;
    }

    @GetMapping("/users")
    @Operation(
            summary = "Listar usuários do workspace",
            description = "Retorna id, name, real_name, email de cada usuário (para teste; use o email em slack.admin-email). Requer scope users:read (e users:read.email para ver email)."
    )
    public ResponseEntity<List<Map<String, String>>> listUsers() {
        String token = slackProperties.getApi().getBotToken();
        if (token == null || token.isBlank()) {
            throw new SlackNotConfiguredException(
                    "SLACK_NOT_CONFIGURED",
                    "List users requires SLACK_BOT_TOKEN and scope users:read. See docs/SLACK_SETUP.md"
            );
        }
        List<Map<String, String>> users = slackClient.listUsers();
        return ResponseEntity.ok(users);
    }
}
