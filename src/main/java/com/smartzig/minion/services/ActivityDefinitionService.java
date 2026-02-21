package com.smartzig.minion.services;

import com.smartzig.minion.vo.activity.ActivityDefinitionRequestVo;
import com.smartzig.minion.vo.activity.ActivityDefinitionResponseVo;
import com.smartzig.minion.vo.activity.ActivityTypeVo;

import java.util.List;

/**
 * CRUD de definições de atividade e tipos de resposta.
 */
public interface ActivityDefinitionService {

    List<ActivityDefinitionResponseVo> findAllActivities();

    ActivityDefinitionResponseVo findActivityById(int id);

    ActivityDefinitionResponseVo createActivity(ActivityDefinitionRequestVo request);

    ActivityDefinitionResponseVo updateActivity(int id, ActivityDefinitionRequestVo request);

    void deleteActivity(int id);

    List<ActivityTypeVo> findAllActivityTypes();

    ActivityTypeVo findActivityTypeById(Long id);
}
