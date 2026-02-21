package com.smartzig.minion.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Ao subir a aplicação, se app.public-base-url estiver definido, loga as URLs
 * para configurar no Slack (Event Subscriptions, Slash Commands, Interactivity).
 * Assim você pode copiar do log e colar no dashboard do Slack quando a URL mudar (ex.: novo ngrok).
 */
@Component
@Order(0)
public class SlackUrlsStartupLogger implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SlackUrlsStartupLogger.class);

    private final AppProperties appProperties;

    public SlackUrlsStartupLogger(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        String interactionsUrl = appProperties.getSlackInteractionsUrl();
        if (interactionsUrl.isEmpty()) {
            log.info("Slack inbound: app.public-base-url não definido. Defina APP_PUBLIC_BASE_URL para ver as Request URLs no log.");
            return;
        }
        log.info("Slack inbound — configure no app Slack (api.slack.com) as Request URLs:");
        log.info("  Event Subscriptions:    {}", appProperties.getSlackEventsUrl());
        log.info("  Slash Commands:         {}", appProperties.getSlackCommandsUrl());
        log.info("  Interactivity (botões): {}", interactionsUrl);
    }
}
