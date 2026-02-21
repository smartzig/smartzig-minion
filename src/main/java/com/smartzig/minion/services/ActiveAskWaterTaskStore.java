package com.smartzig.minion.services;

import com.smartzig.minion.domain.ChannelAndTs;

import java.util.Optional;

/**
 * Armazena a mensagem ativa (channel + ts) por taskId.
 * Quando uma nova ask-water com o mesmo taskId é enviada, a anterior é expirada (atualizada no Slack).
 */
public interface ActiveAskWaterTaskStore {

    Optional<ChannelAndTs> get(String taskId);

    void put(String taskId, String channel, String ts);
}
