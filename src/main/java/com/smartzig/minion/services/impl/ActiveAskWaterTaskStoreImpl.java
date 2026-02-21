package com.smartzig.minion.services.impl;

import com.smartzig.minion.domain.ChannelAndTs;
import com.smartzig.minion.services.ActiveAskWaterTaskStore;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ActiveAskWaterTaskStoreImpl implements ActiveAskWaterTaskStore {

    private final Map<String, ChannelAndTs> store = new ConcurrentHashMap<>();

    @Override
    public Optional<ChannelAndTs> get(String taskId) {
        if (taskId == null || taskId.isBlank()) return Optional.empty();
        return Optional.ofNullable(store.get(taskId));
    }

    @Override
    public void put(String taskId, String channel, String ts) {
        if (taskId == null || taskId.isBlank()) return;
        if (channel != null && ts != null) {
            store.put(taskId, new ChannelAndTs(channel, ts));
        }
    }
}
