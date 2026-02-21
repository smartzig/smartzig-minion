package com.smartzig.minion.repository;

import com.smartzig.minion.domain.activity.LaunchStatus;
import com.smartzig.minion.persistence.ActivityLaunchEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ActivityLaunchRepository extends JpaRepository<ActivityLaunchEntity, Long> {

    Optional<ActivityLaunchEntity> findByChannelIdAndMessageTs(String channelId, String messageTs);

    List<ActivityLaunchEntity> findByStatusAndExpiresAtBefore(LaunchStatus status, Instant instant);

    @Modifying
    @Query("UPDATE ActivityLaunchEntity e SET e.status = 'EXPIRED' WHERE e.status = 'PENDING' AND e.expiresAt < :now")
    int markExpired(@Param("now") Instant now);
}
