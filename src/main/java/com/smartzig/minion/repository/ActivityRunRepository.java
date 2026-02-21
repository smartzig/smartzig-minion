package com.smartzig.minion.repository;

import com.smartzig.minion.domain.activity.RunStatus;
import com.smartzig.minion.persistence.ActivityRunEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ActivityRunRepository extends JpaRepository<ActivityRunEntity, Long> {

    List<ActivityRunEntity> findAllByOrderByTriggeredAtDesc(Pageable pageable);

    List<ActivityRunEntity> findByActivity_IdOrderByTriggeredAtDesc(Integer activityId, Pageable pageable);

    List<ActivityRunEntity> findByStatusOrderByTriggeredAtDesc(RunStatus status, Pageable pageable);

    Optional<ActivityRunEntity> findByActivityLaunch_Id(Long activityLaunchId);
}
