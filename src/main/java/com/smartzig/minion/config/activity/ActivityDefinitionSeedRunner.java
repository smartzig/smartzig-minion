package com.smartzig.minion.config.activity;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartzig.minion.domain.activity.DsType;
import com.smartzig.minion.persistence.ActivityDefinitionEntity;
import com.smartzig.minion.persistence.AnswerTypeEntity;
import com.smartzig.minion.repository.ActivityDefinitionRepository;
import com.smartzig.minion.repository.AnswerTypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;

/**
 * Se a tabela activity_definition estiver vazia, carrega atividades do activities.json (seed).
 */
@Component
public class ActivityDefinitionSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ActivityDefinitionSeedRunner.class);
    private static final String CONFIG_PATH = "activities.json";

    private final ActivityDefinitionRepository activityDefinitionRepository;
    private final AnswerTypeRepository answerTypeRepository;
    private final ObjectMapper objectMapper;

    public ActivityDefinitionSeedRunner(ActivityDefinitionRepository activityDefinitionRepository,
                                        AnswerTypeRepository answerTypeRepository,
                                        ObjectMapper objectMapper) {
        this.activityDefinitionRepository = activityDefinitionRepository;
        this.answerTypeRepository = answerTypeRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (activityDefinitionRepository.count() > 0) {
            return;
        }
        if (answerTypeRepository.count() == 0) {
            AnswerTypeEntity type = new AnswerTypeEntity();
            type.setCode("YES_NO_POSTPONE");
            type.setLabel("Sim / Não / Postergar");
            answerTypeRepository.save(type);
            log.info("Seed: answer_type YES_NO_POSTPONE created");
        }

        try {
            ClassPathResource resource = new ClassPathResource(CONFIG_PATH);
            if (!resource.exists()) {
                log.debug("Seed: {} not found, skipping", CONFIG_PATH);
                return;
            }
            try (InputStream in = resource.getInputStream()) {
                ActivitiesConfigDto dto = objectMapper.readValue(in, ActivitiesConfigDto.class);
                if (dto.activities() == null || dto.activities().isEmpty()) return;
                AnswerTypeEntity answerType = answerTypeRepository.findByCode("YES_NO_POSTPONE")
                        .orElseThrow(() -> new IllegalStateException("answer_type YES_NO_POSTPONE not found"));
                for (ActivityJsonDto a : dto.activities()) {
                    ActivityDefinitionEntity entity = new ActivityDefinitionEntity();
                    entity.setLabel(a.label());
                    entity.setDsType("WORK".equalsIgnoreCase(a.dsType()) ? DsType.WORK : DsType.HOME);
                    entity.setCronjob(a.cronjob());
                    entity.setExpirationMinutes(a.expirationMinutes() > 0 ? a.expirationMinutes() : 60);
                    entity.setChannelName(a.channelName());
                    entity.setAnswerType(answerType);
                    entity.setActionIdPrefix(a.actionIdPrefix());
                    entity.setResponseYes(a.responseYes());
                    entity.setResponseNo(a.responseNo());
                    entity.setResponsePostpone(a.responsePostpone());
                    entity.setEnsureChannel(a.ensureChannel());
                    entity.setAdminEmail(a.adminEmail());
                    activityDefinitionRepository.save(entity);
                }
                log.info("Seed: {} activities loaded from {}", dto.activities().size(), CONFIG_PATH);
            }
        } catch (Exception e) {
            log.warn("Seed: could not load {}: {}", CONFIG_PATH, e.getMessage());
        }
    }
}
