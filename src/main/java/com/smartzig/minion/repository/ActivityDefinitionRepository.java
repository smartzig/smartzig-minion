package com.smartzig.minion.repository;

import com.smartzig.minion.persistence.ActivityDefinitionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ActivityDefinitionRepository extends JpaRepository<ActivityDefinitionEntity, Integer> {

    Optional<ActivityDefinitionEntity> findByActionIdPrefix(String actionIdPrefix);

    List<ActivityDefinitionEntity> findAllByOrderByIdAsc();
}
