package com.smartzig.minion.config.activity;

import com.smartzig.minion.domain.activity.Activity;
import com.smartzig.minion.domain.activity.AnswerType;
import com.smartzig.minion.domain.activity.DsType;
import com.smartzig.minion.persistence.ActivityDefinitionEntity;
import com.smartzig.minion.repository.ActivityDefinitionRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

/**
 * Fonte de definições de atividade a partir do banco de dados. Substitui o JSON quando o CRUD está em uso.
 */
@Component
@Primary
public class DbActivityDefinitionSource implements com.smartzig.minion.repository.ActivityDefinitionSource {

    private final ActivityDefinitionRepository repository;

    public DbActivityDefinitionSource(ActivityDefinitionRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Activity> findAll() {
        return repository.findAllByOrderByIdAsc().stream()
                .map(this::toActivity)
                .toList();
    }

    @Override
    public Optional<Activity> findById(int id) {
        return repository.findById(id).map(this::toActivity);
    }

    @Override
    public Optional<Activity> findByActionIdPrefix(String actionIdPrefix) {
        if (actionIdPrefix == null || actionIdPrefix.isBlank()) return Optional.empty();
        return repository.findByActionIdPrefix(actionIdPrefix).map(this::toActivity);
    }

    private Activity toActivity(ActivityDefinitionEntity e) {
        if (e == null || e.getId() == null) return null;
        return new Activity(
                e.getId(),
                e.getLabel() != null ? e.getLabel() : "",
                e.getDsType() != null ? e.getDsType() : DsType.HOME,
                e.getCronjob() != null ? e.getCronjob() : "",
                e.getExpirationMinutes() > 0 ? e.getExpirationMinutes() : 60,
                e.getChannelName() != null ? e.getChannelName() : "",
                answerTypeFromCode(e.getAnswerType() != null ? e.getAnswerType().getCode() : "YES_NO_POSTPONE"),
                e.getActionIdPrefix() != null ? e.getActionIdPrefix() : "",
                e.getResponseYes() != null ? e.getResponseYes() : "",
                e.getResponseNo() != null ? e.getResponseNo() : "",
                e.getResponsePostpone() != null ? e.getResponsePostpone() : "",
                e.isEnsureChannel(),
                e.getAdminEmail() != null ? e.getAdminEmail() : ""
        );
    }

    private static AnswerType answerTypeFromCode(String code) {
        if (code == null) return AnswerType.YES_NO_POSTPONE;
        try {
            return AnswerType.valueOf(code);
        } catch (IllegalArgumentException ex) {
            return AnswerType.YES_NO_POSTPONE;
        }
    }
}
