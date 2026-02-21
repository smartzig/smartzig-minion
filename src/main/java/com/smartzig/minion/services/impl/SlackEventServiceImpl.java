package com.smartzig.minion.services.impl;

import com.smartzig.minion.services.SlackEventService;
import com.smartzig.minion.vo.slack.SlackEventEnvelopeVo;
import com.smartzig.minion.vo.slack.SlackSlashCommandVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SlackEventServiceImpl implements SlackEventService {

    private static final Logger log = LoggerFactory.getLogger(SlackEventServiceImpl.class);

    @Override
    public void handleEvent(SlackEventEnvelopeVo envelope) {
        if (envelope == null || envelope.event() == null) {
            return;
        }
        log.info("Slack event received: type={}, channel={}, user={}",
                envelope.event().type(),
                envelope.event().channel(),
                envelope.event().user());
        // Processamento de negócio (ex: app_mention, message) pode ser estendido aqui
    }

    @Override
    public void handleSlashCommand(SlackSlashCommandVo command) {
        if (command == null) {
            return;
        }
        log.info("Slack slash command: command={}, text={}, userId={}, channelId={}",
                command.command(),
                command.text(),
                command.userId(),
                command.channelId());
        // Resposta ao usuário pode usar command.responseUrl() para POST de mensagem
    }
}
