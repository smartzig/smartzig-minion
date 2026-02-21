package com.smartzig.minion.services.impl;

import com.smartzig.minion.domain.activity.DsType;
import com.smartzig.minion.exceptions.SlackClientException;
import com.smartzig.minion.persistence.ActivityDefinitionEntity;
import com.smartzig.minion.persistence.AnswerTypeEntity;
import com.smartzig.minion.repository.ActivityDefinitionRepository;
import com.smartzig.minion.repository.AnswerTypeRepository;
import com.smartzig.minion.services.ActivityDefinitionService;
import com.smartzig.minion.vo.activity.ActivityDefinitionRequestVo;
import com.smartzig.minion.vo.activity.ActivityDefinitionResponseVo;
import com.smartzig.minion.vo.activity.ActivityTypeVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class ActivityDefinitionServiceImpl implements ActivityDefinitionService {

    private final ActivityDefinitionRepository activityDefinitionRepository;
    private final AnswerTypeRepository answerTypeRepository;

    public ActivityDefinitionServiceImpl(ActivityDefinitionRepository activityDefinitionRepository,
                                        AnswerTypeRepository answerTypeRepository) {
        this.activityDefinitionRepository = activityDefinitionRepository;
        this.answerTypeRepository = answerTypeRepository;
    }

    @Override
    public List<ActivityDefinitionResponseVo> findAllActivities() {
        return activityDefinitionRepository.findAllByOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public ActivityDefinitionResponseVo findActivityById(int id) {
        ActivityDefinitionEntity e = activityDefinitionRepository.findById(id)
                .orElseThrow(() -> new SlackClientException("ACTIVITY_NOT_FOUND", "Activity not found: " + id));
        return toResponse(e);
    }

    @Override
    @Transactional
    public ActivityDefinitionResponseVo createActivity(ActivityDefinitionRequestVo request) {
        if (activityDefinitionRepository.findByActionIdPrefix(request.actionIdPrefix()).isPresent()) {
            throw new SlackClientException("ACTION_ID_CONFLICT", "Já existe atividade com action_id_prefix: " + request.actionIdPrefix());
        }
        AnswerTypeEntity answerType = answerTypeRepository.findById(request.answerTypeId())
                .orElseThrow(() -> new SlackClientException("ANSWER_TYPE_NOT_FOUND", "Answer type not found: " + request.answerTypeId()));
        ActivityDefinitionEntity e = new ActivityDefinitionEntity();
        mapRequestToEntity(request, e, answerType);
        e = activityDefinitionRepository.save(e);
        return toResponse(e);
    }

    @Override
    @Transactional
    public ActivityDefinitionResponseVo updateActivity(int id, ActivityDefinitionRequestVo request) {
        ActivityDefinitionEntity e = activityDefinitionRepository.findById(id)
                .orElseThrow(() -> new SlackClientException("ACTIVITY_NOT_FOUND", "Activity not found: " + id));
        activityDefinitionRepository.findByActionIdPrefix(request.actionIdPrefix())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new SlackClientException("ACTION_ID_CONFLICT", "Já existe outra atividade com action_id_prefix: " + request.actionIdPrefix());
                });
        AnswerTypeEntity answerType = answerTypeRepository.findById(request.answerTypeId())
                .orElseThrow(() -> new SlackClientException("ANSWER_TYPE_NOT_FOUND", "Answer type not found: " + request.answerTypeId()));
        mapRequestToEntity(request, e, answerType);
        e.setUpdatedAt(Instant.now());
        e = activityDefinitionRepository.save(e);
        return toResponse(e);
    }

    @Override
    @Transactional
    public void deleteActivity(int id) {
        if (!activityDefinitionRepository.existsById(id)) {
            throw new SlackClientException("ACTIVITY_NOT_FOUND", "Activity not found: " + id);
        }
        activityDefinitionRepository.deleteById(id);
    }

    @Override
    public List<ActivityTypeVo> findAllActivityTypes() {
        return answerTypeRepository.findAll().stream()
                .map(this::toTypeVo)
                .toList();
    }

    @Override
    public ActivityTypeVo findActivityTypeById(Long id) {
        AnswerTypeEntity e = answerTypeRepository.findById(id)
                .orElseThrow(() -> new SlackClientException("ANSWER_TYPE_NOT_FOUND", "Answer type not found: " + id));
        return toTypeVo(e);
    }

    private void mapRequestToEntity(ActivityDefinitionRequestVo request, ActivityDefinitionEntity e, AnswerTypeEntity answerType) {
        e.setLabel(request.label());
        e.setDsType("WORK".equalsIgnoreCase(request.dsType()) ? DsType.WORK : DsType.HOME);
        e.setCronjob(request.cronjob());
        e.setExpirationMinutes(request.expirationMinutes());
        e.setChannelName(request.channelName());
        e.setAnswerType(answerType);
        e.setActionIdPrefix(request.actionIdPrefix());
        e.setResponseYes(request.responseYes());
        e.setResponseNo(request.responseNo());
        e.setResponsePostpone(request.responsePostpone());
        e.setEnsureChannel(request.ensureChannel());
        e.setAdminEmail(request.adminEmail());
    }

    private ActivityDefinitionResponseVo toResponse(ActivityDefinitionEntity e) {
        return new ActivityDefinitionResponseVo(
                e.getId(),
                e.getLabel(),
                e.getDsType() != null ? e.getDsType().name() : "HOME",
                e.getCronjob(),
                e.getExpirationMinutes(),
                e.getChannelName(),
                e.getAnswerType() != null ? e.getAnswerType().getId() : null,
                e.getAnswerType() != null ? e.getAnswerType().getCode() : null,
                e.getActionIdPrefix(),
                e.getResponseYes(),
                e.getResponseNo(),
                e.getResponsePostpone(),
                e.isEnsureChannel(),
                e.getAdminEmail(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    private ActivityTypeVo toTypeVo(AnswerTypeEntity e) {
        return new ActivityTypeVo(e.getId(), e.getCode(), e.getLabel());
    }
}
