package com.smartzig.minion.services;

import com.smartzig.minion.domain.activity.Answer;
import com.smartzig.minion.domain.activity.LaunchStatus;
import com.smartzig.minion.domain.activity.RunStatus;
import com.smartzig.minion.persistence.ActivityLaunchEntity;
import com.smartzig.minion.persistence.ActivityRunEntity;
import com.smartzig.minion.repository.ActivityLaunchRepository;
import com.smartzig.minion.repository.ActivityRunRepository;
import com.smartzig.minion.rest.SlackClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartzig.minion.domain.activity.Activity;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Registra lançamento de atividade e atualiza com resposta (quem clicou, qual botão, e-mail) ou expiração.
 * Integra com ActivityRun quando runId é informado.
 */
@Service
public class ActivityLaunchService {

    private static final Logger log = LoggerFactory.getLogger(ActivityLaunchService.class);

    private final ActivityLaunchRepository repository;
    private final ActivityRunRepository activityRunRepository;
    private final SlackClient slackClient;

    public ActivityLaunchService(ActivityLaunchRepository repository,
                                 ActivityRunRepository activityRunRepository,
                                 SlackClient slackClient) {
        this.repository = repository;
        this.activityRunRepository = activityRunRepository;
        this.slackClient = slackClient;
    }

    /**
     * Cria registro de lançamento (PENDING). Se runId for informado, vincula o run e atualiza para WAITING_ANSWER.
     */
    @Transactional
    public ActivityLaunchEntity recordLaunch(Activity activity, String channelId, String messageTs, String taskId, Long runId) {
        int expirationMinutes = activity.expirationMinutes() > 0 ? activity.expirationMinutes() : 60;
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expirationMinutes * 60L);

        ActivityLaunchEntity entity = new ActivityLaunchEntity();
        entity.setActivityId(activity.id());
        entity.setChannelId(channelId);
        entity.setMessageTs(messageTs);
        entity.setLaunchedAt(now);
        entity.setExpiresAt(expiresAt);
        entity.setStatus(LaunchStatus.PENDING);
        entity.setTaskId(taskId);
        ActivityLaunchEntity saved = repository.save(entity);

        if (runId != null) {
            final ActivityLaunchEntity launchForRun = saved;
            activityRunRepository.findById(runId).ifPresent(run -> {
                run.setActivityLaunch(launchForRun);
                run.setStatus(RunStatus.WAITING_ANSWER);
                run.setExpiresAt(expiresAt);
                run.setUpdatedAt(Instant.now());
                activityRunRepository.save(run);
            });
        }
        return saved;
    }

    /** Sobrecarga sem runId (comportamento anterior). */
    @Transactional
    public ActivityLaunchEntity recordLaunch(Activity activity, String channelId, String messageTs, String taskId) {
        return recordLaunch(activity, channelId, messageTs, taskId, null);
    }

    /**
     * Atualiza o lançamento com a resposta do usuário (quem clicou, qual botão, e-mail quando disponível).
     * Se existir run vinculado, atualiza o run para COMPLETED.
     */
    @Transactional
    public Optional<ActivityLaunchEntity> recordAnswer(String channelId, String messageTs, String respondentUserId, Answer answer) {
        return repository.findByChannelIdAndMessageTs(channelId, messageTs)
                .map(entity -> {
                    if (entity.getStatus() != LaunchStatus.PENDING) {
                        log.debug("Launch already answered/expired: id={}", entity.getId());
                        return entity;
                    }
                    String email = slackClient.getUserEmail(respondentUserId).orElse(null);
                    entity.setStatus(LaunchStatus.ANSWERED);
                    entity.setRespondentUserId(respondentUserId);
                    entity.setRespondentEmail(email);
                    entity.setAnswer(answer);
                    ActivityLaunchEntity saved = repository.save(entity);
                    final long launchId = saved.getId();

                    activityRunRepository.findByActivityLaunch_Id(launchId).ifPresent(run -> {
                        run.setStatus(RunStatus.COMPLETED);
                        run.setAnswer(answer);
                        run.setRespondentUserId(respondentUserId);
                        run.setRespondentEmail(email);
                        run.setUpdatedAt(Instant.now());
                        activityRunRepository.save(run);
                    });

                    log.debug("Activity launch answered: id={}, userId={}, answer={}", saved.getId(), respondentUserId, answer);
                    return saved;
                });
    }

    /**
     * Marca lançamentos PENDING cujo expiresAt já passou como EXPIRED. Atualiza runs vinculados.
     */
    @Transactional
    public int markExpired() {
        Instant now = Instant.now();
        List<ActivityLaunchEntity> toExpire = repository.findByStatusAndExpiresAtBefore(LaunchStatus.PENDING, now);
        for (ActivityLaunchEntity launch : toExpire) {
            activityRunRepository.findByActivityLaunch_Id(launch.getId()).ifPresent(run -> {
                run.setStatus(RunStatus.EXPIRED);
                run.setUpdatedAt(Instant.now());
                activityRunRepository.save(run);
            });
            launch.setStatus(LaunchStatus.EXPIRED);
            repository.save(launch);
        }
        if (!toExpire.isEmpty()) {
            log.info("Marked {} activity launch(es) as EXPIRED", toExpire.size());
        }
        return toExpire.size();
    }
}
