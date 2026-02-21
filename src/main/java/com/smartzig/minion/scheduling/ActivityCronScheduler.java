package com.smartzig.minion.scheduling;

import com.smartzig.minion.persistence.ActivityDefinitionEntity;
import com.smartzig.minion.repository.ActivityDefinitionRepository;
import com.smartzig.minion.services.ActivityRunService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.scheduling.support.CronExpression;

/**
 * Dispara execuções (runs) de atividades cujo cron coincide com o minuto atual.
 * Usa last_cron_triggered_at para não disparar duas vezes no mesmo minuto.
 */
@Component
public class ActivityCronScheduler {

    private static final Logger log = LoggerFactory.getLogger(ActivityCronScheduler.class);

    private final ActivityDefinitionRepository activityDefinitionRepository;
    private final ActivityRunService activityRunService;

    public ActivityCronScheduler(ActivityDefinitionRepository activityDefinitionRepository,
                                 ActivityRunService activityRunService) {
        this.activityDefinitionRepository = activityDefinitionRepository;
        this.activityRunService = activityRunService;
    }

    @Scheduled(cron = "0 * * * * *") /* a cada minuto, no segundo 0 */
    @Transactional
    public void triggerScheduledRuns() {
        List<ActivityDefinitionEntity> activities = activityDefinitionRepository.findAllByOrderByIdAsc();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime minuteStart = now.truncatedTo(ChronoUnit.MINUTES);
        Instant minuteStartInstant = minuteStart.atZone(ZoneId.systemDefault()).toInstant();

        for (ActivityDefinitionEntity activity : activities) {
            String cronExpr = activity.getCronjob();
            if (cronExpr == null || cronExpr.isBlank()) continue;

            String withSeconds = cronExpr.trim().split("\\s+").length == 5 ? "0 " + cronExpr.trim() : cronExpr.trim();
            try {
                CronExpression expression = CronExpression.parse(withSeconds);
                LocalDateTime prev = minuteStart.minusSeconds(1);
                LocalDateTime next = expression.next(prev);
                if (next == null) continue;
                LocalDateTime nextMinute = next.truncatedTo(ChronoUnit.MINUTES);
                if (!nextMinute.equals(minuteStart)) continue;

                if (activity.getLastCronTriggeredAt() != null && !activity.getLastCronTriggeredAt().isBefore(minuteStartInstant)) {
                    continue;
                }

                try {
                    activityRunService.runNow(activity.getId());
                    activity.setLastCronTriggeredAt(minuteStartInstant);
                    activityDefinitionRepository.save(activity);
                    log.info("Cron triggered run for activity id={}, label={}", activity.getId(), activity.getLabel());
                } catch (Exception e) {
                    log.warn("Cron run failed for activity id={}: {}", activity.getId(), e.getMessage());
                }
            } catch (Exception e) {
                log.debug("Invalid cron or skip activity id={}: {}", activity.getId(), e.getMessage());
            }
        }
    }
}
