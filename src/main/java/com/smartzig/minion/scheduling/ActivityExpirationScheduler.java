package com.smartzig.minion.scheduling;

import com.smartzig.minion.services.ActivityLaunchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executor;

/**
 * Marca como EXPIRED os lançamentos de atividade que passaram do tempo e ninguém respondeu.
 * O trabalho é executado no executor de virtual threads para não bloquear a thread do scheduler.
 */
@Component
public class ActivityExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ActivityExpirationScheduler.class);

    private final ActivityLaunchService activityLaunchService;
    private final Executor asyncExecutor;

    public ActivityExpirationScheduler(ActivityLaunchService activityLaunchService,
                                       @Qualifier("asyncExecutor") Executor asyncExecutor) {
        this.activityLaunchService = activityLaunchService;
        this.asyncExecutor = asyncExecutor;
    }

    @Scheduled(fixedDelayString = "${app.activity-expiration-interval-ms:60000}")
    public void markExpiredLaunches() {
        asyncExecutor.execute(() -> {
            int count = activityLaunchService.markExpired();
            if (count > 0) {
                log.debug("Marked {} activity launch(es) as EXPIRED", count);
            }
        });
    }
}
