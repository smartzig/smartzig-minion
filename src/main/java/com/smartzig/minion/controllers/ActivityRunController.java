package com.smartzig.minion.controllers;

import com.smartzig.minion.domain.activity.RunStatus;
import com.smartzig.minion.exceptions.SlackClientException;
import com.smartzig.minion.persistence.ActivityRunEntity;
import com.smartzig.minion.services.ActivityRunService;
import com.smartzig.minion.vo.activity.ActivityRunRequestVo;
import com.smartzig.minion.vo.activity.ActivityRunResponseVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

/**
 * CRUD e listagem de execuções (runs) de atividades.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Activity Runs", description = "Histórico e disparo de execuções de atividades")
public class ActivityRunController {

    private final ActivityRunService activityRunService;

    public ActivityRunController(ActivityRunService activityRunService) {
        this.activityRunService = activityRunService;
    }

    @GetMapping("/runs")
    @Operation(summary = "Listar runs", description = "Lista com paginação. Filtros opcionais: activityId, status.")
    public ResponseEntity<List<ActivityRunResponseVo>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Integer activityId,
            @RequestParam(required = false) String status) {
        List<ActivityRunEntity> list;
        if (activityId != null) {
            list = activityRunService.findByActivityId(activityId, page, size);
        } else if (status != null && !status.isBlank()) {
            try {
                RunStatus runStatus = RunStatus.valueOf(status.toUpperCase());
                list = activityRunService.findByStatus(runStatus, page, size);
            } catch (IllegalArgumentException e) {
                list = activityRunService.findAll(page, size);
            }
        } else {
            list = activityRunService.findAll(page, size);
        }
        return ResponseEntity.ok(list.stream().map(this::toVo).collect(Collectors.toList()));
    }

    @GetMapping("/runs/{id}")
    @Operation(summary = "Buscar run por id")
    public ResponseEntity<ActivityRunResponseVo> get(@PathVariable Long id) {
        return activityRunService.findById(id)
                .map(this::toVo)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/runs")
    @Operation(summary = "Criar run", description = "Cria uma run. startImmediately=true (default): dispara agora. false: cria como SCHEDULED (use POST /runs/{id}/start para iniciar).")
    public ResponseEntity<ActivityRunResponseVo> create(@RequestBody(required = false) ActivityRunRequestVo request) {
        int activityId = request != null && request.activityId() != null ? request.activityId() : 0;
        if (activityId <= 0) {
            return ResponseEntity.badRequest().build();
        }
        String[] params = request != null && request.params() != null && !request.params().isEmpty()
                ? request.params().toArray(new String[0])
                : new String[0];
        boolean startImmediately = request == null || request.startImmediately() == null || request.startImmediately();
        ActivityRunEntity run = startImmediately
                ? activityRunService.runNow(activityId, params)
                : activityRunService.createScheduled(activityId, params);
        return ResponseEntity.status(HttpStatus.CREATED).body(toVo(run));
    }

    @PostMapping("/runs/{id}/start")
    @Operation(summary = "Iniciar run agendada", description = "Dispara uma run em status SCHEDULED.")
    public ResponseEntity<ActivityRunResponseVo> start(@PathVariable Long id) {
        try {
            ActivityRunEntity run = activityRunService.start(id);
            return ResponseEntity.ok(toVo(run));
        } catch (SlackClientException e) {
            if ("RUN_NOT_FOUND".equals(e.getCode())) return ResponseEntity.notFound().build();
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/runs/{id}/pause")
    @Operation(summary = "Pausar run", description = "Coloca run RUNNING ou WAITING_ANSWER em PAUSED.")
    public ResponseEntity<ActivityRunResponseVo> pause(@PathVariable Long id) {
        try {
            ActivityRunEntity run = activityRunService.pause(id);
            return ResponseEntity.ok(toVo(run));
        } catch (SlackClientException e) {
            if ("RUN_NOT_FOUND".equals(e.getCode())) return ResponseEntity.notFound().build();
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/runs/{id}/resume")
    @Operation(summary = "Retomar run", description = "Coloca run PAUSED em WAITING_ANSWER.")
    public ResponseEntity<ActivityRunResponseVo> resume(@PathVariable Long id) {
        try {
            ActivityRunEntity run = activityRunService.resume(id);
            return ResponseEntity.ok(toVo(run));
        } catch (SlackClientException e) {
            if ("RUN_NOT_FOUND".equals(e.getCode())) return ResponseEntity.notFound().build();
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/runs/{id}")
    @Operation(summary = "Excluir run")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!activityRunService.findById(id).isPresent()) {
            return ResponseEntity.notFound().build();
        }
        activityRunService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    private ActivityRunResponseVo toVo(ActivityRunEntity e) {
        return new ActivityRunResponseVo(
                e.getId(),
                e.getActivity() != null ? e.getActivity().getId() : null,
                e.getActivity() != null ? e.getActivity().getLabel() : null,
                e.getStatus() != null ? e.getStatus().name() : null,
                e.getAnswer() != null ? e.getAnswer().name() : null,
                e.getRespondentUserId(),
                e.getRespondentEmail(),
                e.getTriggeredAt(),
                e.getExpiresAt(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }
}
