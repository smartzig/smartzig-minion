package com.smartzig.minion.config.activity;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartzig.minion.domain.activity.Activity;
import com.smartzig.minion.domain.activity.AnswerType;
import com.smartzig.minion.domain.activity.DsType;
import com.smartzig.minion.repository.ActivityDefinitionSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Carrega atividades do JSON (classpath:activities.json). No futuro pode coexistir com DbActivityDefinitionSource.
 */
/** Desativado: uso DbActivityDefinitionSource + seed a partir do JSON. Mantido para referência/fallback manual. */
// @Component
public class JsonActivityDefinitionSource implements ActivityDefinitionSource {

    private static final Logger log = LoggerFactory.getLogger(JsonActivityDefinitionSource.class);
    private static final String CONFIG_PATH = "activities.json";

    private final List<Activity> activities;
    private final Map<Integer, Activity> byId;
    private final Map<String, Activity> byActionIdPrefix;

    public JsonActivityDefinitionSource(ObjectMapper objectMapper) {
        this.activities = load(objectMapper);
        this.byId = activities.stream().collect(Collectors.toMap(Activity::id, a -> a));
        this.byActionIdPrefix = activities.stream()
                .filter(a -> a.actionIdPrefix() != null && !a.actionIdPrefix().isBlank())
                .collect(Collectors.toMap(Activity::actionIdPrefix, a -> a));
    }

    private static List<Activity> load(ObjectMapper objectMapper) {
        try {
            ClassPathResource resource = new ClassPathResource(CONFIG_PATH);
            if (!resource.exists()) {
                LoggerFactory.getLogger(JsonActivityDefinitionSource.class).warn("{} not found; no activities loaded.", CONFIG_PATH);
                return List.of();
            }
            try (InputStream in = resource.getInputStream()) {
                ActivitiesConfigDto dto = objectMapper.readValue(in, ActivitiesConfigDto.class);
                return dto.activities().stream()
                        .map(JsonActivityDefinitionSource::toActivity)
                        .collect(Collectors.toList());
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load " + CONFIG_PATH + ": " + e.getMessage(), e);
        }
    }

    private static Activity toActivity(ActivityJsonDto d) {
        DsType dsType = "WORK".equalsIgnoreCase(d.dsType()) ? DsType.WORK : DsType.HOME;
        AnswerType answerType = AnswerType.YES_NO_POSTPONE;
        return new Activity(
                d.id(),
                d.label(),
                dsType,
                d.cronjob(),
                d.expirationMinutes() > 0 ? d.expirationMinutes() : 60,
                d.channelName(),
                answerType,
                d.actionIdPrefix(),
                d.responseYes(),
                d.responseNo(),
                d.responsePostpone(),
                d.ensureChannel(),
                d.adminEmail()
        );
    }

    @Override
    public List<Activity> findAll() {
        return List.copyOf(activities);
    }

    @Override
    public Optional<Activity> findById(int id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<Activity> findByActionIdPrefix(String actionIdPrefix) {
        if (actionIdPrefix == null || actionIdPrefix.isBlank()) return Optional.empty();
        return Optional.ofNullable(byActionIdPrefix.get(actionIdPrefix));
    }
}
