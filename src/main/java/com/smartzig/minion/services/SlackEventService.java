package com.smartzig.minion.services;

import com.smartzig.minion.vo.slack.SlackEventEnvelopeVo;
import com.smartzig.minion.vo.slack.SlackSlashCommandVo;

/**
 * Processa eventos e slash commands recebidos do Slack (inbound).
 */
public interface SlackEventService {

    void handleEvent(SlackEventEnvelopeVo envelope);

    void handleSlashCommand(SlackSlashCommandVo command);
}
