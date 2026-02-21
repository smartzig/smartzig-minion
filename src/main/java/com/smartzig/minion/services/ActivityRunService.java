package com.smartzig.minion.services;

import com.smartzig.minion.activity.launch.ActivityLaunchOrchestrator;
import com.smartzig.minion.domain.activity.RunStatus;
import com.smartzig.minion.exceptions.SlackClientException;
import com.smartzig.minion.persistence.ActivityDefinitionEntity;
import com.smartzig.minion.persistence.ActivityRunEntity;
import com.smartzig.minion.repository.ActivityDefinitionRepository;
import com.smartzig.minion.repository.ActivityRunRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Serviço de execuções (runs) de atividades: criar run, disparar agora (manual ou agendado) e listar histórico.
 */
@Service
public class ActivityRunService {

    private static final Logger log = LoggerFactory.getLogger(ActivityRunService.class);

    private final ActivityRunRepository activityRunRepository;
    private final ActivityDefinitionRepository activityDefinitionRepository;
    private final ActivityLaunchOrchestrator activityLaunchOrchestrator;

    public ActivityRunService(ActivityRunRepository activityRunRepository,
                              ActivityDefinitionRepository activityDefinitionRepository,
                              ActivityLaunchOrchestrator activityLaunchOrchestrator) {
        this.activityRunRepository = activityRunRepository;
        this.activityDefinitionRepository = activityDefinitionRepository;
        this.activityLaunchOrchestrator = activityLaunchOrchestrator;
    }

    private static final String PARAMS_SEP = "\u2063";

    /**
     * Cria uma run em status RUNNING para a atividade. O launch (envio no Slack) deve ser feito em seguida
     * passando o runId ao orquestrador; o recordLaunch vinculará a run e mudará para WAITING_ANSWER.
     */
    @Transactional
    public ActivityRunEntity createRun(int activityId) {
        ActivityDefinitionEntity activity = activityDefinitionRepository.findById(activityId)
                .orElseThrow(() -> new SlackClientException("ACTIVITY_NOT_FOUND", "Activity not found: " + activityId));
        ActivityRunEntity run = new ActivityRunEntity();
        run.setActivity(activity);
        run.setStatus(RunStatus.RUNNING);
        run.setTriggeredAt(Instant.now());
        run.setCreatedAt(Instant.now());
        run.setUpdatedAt(Instant.now());
        run = activityRunRepository.save(run);
        return run;
    }

    /**
     * Cria uma run em status SCHEDULED (não envia ao Slack). Use {@link #start(Long)} para disparar depois.
     */
    @Transactional
    public ActivityRunEntity createScheduled(int activityId, String... params) {
        ActivityDefinitionEntity activity = activityDefinitionRepository.findById(activityId)
                .orElseThrow(() -> new SlackClientException("ACTIVITY_NOT_FOUND", "Activity not found: " + activityId));
        ActivityRunEntity run = new ActivityRunEntity();
        run.setActivity(activity);
        run.setStatus(RunStatus.SCHEDULED);
        run.setTriggeredAt(null);
        run.setScheduledParams(params == null || params.length == 0 ? null : String.join(PARAMS_SEP, params));
        run.setCreatedAt(Instant.now());
        run.setUpdatedAt(Instant.now());
        return activityRunRepository.save(run);
    }

    /**
     * Inicia uma run agendada (SCHEDULED): envia a atividade no Slack e atualiza status.
     */
    @Transactional
    public ActivityRunEntity start(Long runId) {
        ActivityRunEntity run = activityRunRepository.findById(runId)
                .orElseThrow(() -> new SlackClientException("RUN_NOT_FOUND", "Run not found: " + runId));
        if (run.getStatus() != RunStatus.SCHEDULED) {
            throw new SlackClientException("RUN_NOT_SCHEDULED", "Run must be SCHEDULED to start: " + run.getStatus());
        }
        String[] params = parseScheduledParams(run.getScheduledParams());
        run.setStatus(RunStatus.RUNNING);
        run.setTriggeredAt(Instant.now());
        run.setUpdatedAt(Instant.now());
        run = activityRunRepository.save(run);
        try {
            activityLaunchOrchestrator.launchActivity(
                    run.getActivity().getId(), null, null, run.getId(), params);
        } catch (Exception e) {
            run.setStatus(RunStatus.EXPIRED);
            run.setUpdatedAt(Instant.now());
            activityRunRepository.save(run);
            throw e;
        }
        return activityRunRepository.findById(run.getId()).orElse(run);
    }

    private static String[] parseScheduledParams(String scheduledParams) {
        if (scheduledParams == null || scheduledParams.isEmpty()) {
            return new String[0];
        }
        return scheduledParams.split(PARAMS_SEP, -1);
    }

    /**
     * Pausa uma run (RUNNING ou WAITING_ANSWER → PAUSED).
     */
    @Transactional
    public ActivityRunEntity pause(Long runId) {
        ActivityRunEntity run = activityRunRepository.findById(runId)
                .orElseThrow(() -> new SlackClientException("RUN_NOT_FOUND", "Run not found: " + runId));
        if (run.getStatus() != RunStatus.RUNNING && run.getStatus() != RunStatus.WAITING_ANSWER) {
            throw new SlackClientException("RUN_CANNOT_PAUSE", "Run can only be paused when RUNNING or WAITING_ANSWER: " + run.getStatus());
        }
        run.setStatus(RunStatus.PAUSED);
        run.setUpdatedAt(Instant.now());
        return activityRunRepository.save(run);
    }

    /**
     * Retoma uma run pausada (PAUSED → WAITING_ANSWER).
     */
    @Transactional
    public ActivityRunEntity resume(Long runId) {
        ActivityRunEntity run = activityRunRepository.findById(runId)
                .orElseThrow(() -> new SlackClientException("RUN_NOT_FOUND", "Run not found: " + runId));
        if (run.getStatus() != RunStatus.PAUSED) {
            throw new SlackClientException("RUN_CANNOT_RESUME", "Run can only be resumed when PAUSED: " + run.getStatus());
        }
        run.setStatus(RunStatus.WAITING_ANSWER);
        run.setUpdatedAt(Instant.now());
        return activityRunRepository.save(run);
    }

    /**
     * Dispara uma execução agora: cria a run, envia a atividade no Slack e vincula o launch.
     *
     * @param activityId id da atividade
     * @param params     parâmetros para o label (ex.: nome da planta para {0})
     * @return run criada (já em WAITING_ANSWER após o envio)
     */
    @Transactional
    public ActivityRunEntity runNow(int activityId, String... params) {
        ActivityRunEntity run = createRun(activityId);
        try {
            activityLaunchOrchestrator.launchActivity(activityId, null, null, run.getId(), params);
        } catch (Exception e) {
            run.setStatus(RunStatus.EXPIRED);
            run.setUpdatedAt(Instant.now());
            activityRunRepository.save(run);
            throw e;
        }
        return activityRunRepository.findById(run.getId()).orElse(run);
    }

    public Optional<ActivityRunEntity> findById(Long id) {
        return activityRunRepository.findById(id);
    }

    public List<ActivityRunEntity> findAll(int page, int size) {
        return activityRunRepository.findAllByOrderByTriggeredAtDesc(PageRequest.of(page, size));
    }

    public List<ActivityRunEntity> findByActivityId(Integer activityId, int page, int size) {
        return activityRunRepository.findByActivity_IdOrderByTriggeredAtDesc(activityId, PageRequest.of(page, size));
    }

    public List<ActivityRunEntity> findByStatus(RunStatus status, int page, int size) {
        return activityRunRepository.findByStatusOrderByTriggeredAtDesc(status, PageRequest.of(page, size));
    }

    @Transactional
    public void deleteById(Long id) {
        activityRunRepository.deleteById(id);
    }
}
