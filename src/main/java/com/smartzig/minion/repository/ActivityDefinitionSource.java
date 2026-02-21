package com.smartzig.minion.repository;

import com.smartzig.minion.domain.activity.Activity;

import java.util.List;
import java.util.Optional;

/**
 * Fonte das definições de atividade (JSON hoje; base de dados no futuro).
 */
public interface ActivityDefinitionSource {

    List<Activity> findAll();

    Optional<Activity> findById(int id);

    Optional<Activity> findByActionIdPrefix(String actionIdPrefix);
}
