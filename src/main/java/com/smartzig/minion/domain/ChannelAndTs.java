package com.smartzig.minion.domain;

/**
 * Identificador de uma mensagem no Slack (canal + timestamp).
 */
public record ChannelAndTs(String channel, String ts) {
    public ChannelAndTs {
        if (channel == null || channel.isBlank()) throw new IllegalArgumentException("channel required");
        if (ts == null || ts.isBlank()) throw new IllegalArgumentException("ts required");
    }
}
