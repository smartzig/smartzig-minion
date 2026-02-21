package com.smartzig.minion.controllers;

import com.smartzig.minion.activity.launch.ActivityLaunchOrchestrator;
import com.smartzig.minion.domain.activity.Activity;
import com.smartzig.minion.repository.ActivityDefinitionSource;
import com.smartzig.minion.vo.slack.ActivityLaunchRequestVo;
import com.smartzig.minion.vo.slack.SendMessageResponseVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * API de atividades (definidas em activities.json; no futuro em base).
 */
@RestController
@RequestMapping("/api/activities")
@Tag(name = "Activities", description = "Listar e lançar atividades")
public class ActivityController {

    private final ActivityDefinitionSource activityDefinitionSource;
    private final ActivityLaunchOrchestrator activityLaunchOrchestrator;

    public ActivityController(ActivityDefinitionSource activityDefinitionSource,
                              ActivityLaunchOrchestrator activityLaunchOrchestrator) {
        this.activityDefinitionSource = activityDefinitionSource;
        this.activityLaunchOrchestrator = activityLaunchOrchestrator;
    }

    @GetMapping
    @Operation(summary = "Listar atividades", description = "Atividades carregadas de activities.json")
    public ResponseEntity<List<Map<String, Object>>> list() {
        List<Map<String, Object>> list = activityDefinitionSource.findAll().stream()
                .map(this::toMap)
                .collect(Collectors.toList());
        return ResponseEntity.ok(list);
    }

    @PostMapping("/{id}/launch")
    @Operation(summary = "Lançar atividade", description = "Envia a pergunta no Slack e registra o launch (channel da atividade). Request único para atividades YES_NO_POSTPONE.")
    public ResponseEntity<SendMessageResponseVo> launch(
            @PathVariable int id,
            @RequestBody(required = false) ActivityLaunchRequestVo body) {

        String taskId = body != null ? body.taskId() : null;
        String[] params = (body != null && body.params() != null) ? body.params().toArray(new String[0]) : new String[0];
        var result = activityLaunchOrchestrator.launchActivity(id, null, taskId, null, params);
        return ResponseEntity.ok(new SendMessageResponseVo(
                "sent",
                result.channelId() != null ? result.channelId() : "",
                result.messageTs(),
                "api"
        ));
    }

    private Map<String, Object> toMap(Activity a) {
        return Map.of(
                "id", a.id(),
                "label", a.label(),
                "dsType", a.dsType().name(),
                "cronjob", a.cronjob(),
                "expirationMinutes", a.expirationMinutes(),
                "channelName", a.channelName(),
                "idAnswerType", a.idAnswerType().name(),
                "actionIdPrefix", a.actionIdPrefix(),
                "ensureChannel", a.ensureChannel()
        );
    }

}
