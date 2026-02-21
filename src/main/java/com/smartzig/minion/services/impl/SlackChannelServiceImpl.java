package com.smartzig.minion.services.impl;

import com.smartzig.minion.exceptions.SlackClientException;
import com.smartzig.minion.rest.SlackClient;
import com.smartzig.minion.services.SlackChannelService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Garante canal existente e admin no canal (cria canal e convida por e-mail).
 */
@Service
public class SlackChannelServiceImpl implements SlackChannelService {

    private static final Logger log = LoggerFactory.getLogger(SlackChannelServiceImpl.class);
    private static final String ALREADY_IN_CHANNEL = "already_in_channel";

    private final SlackClient slackClient;

    public SlackChannelServiceImpl(SlackClient slackClient) {
        this.slackClient = slackClient;
    }

    @Override
    public String ensureChannelWithAdmin(String channelName, String adminEmail) {
        if (channelName == null || channelName.isBlank()) {
            throw new IllegalArgumentException("channelName is required");
        }
        String channelId = slackClient.createChannelOrGetId(channelName);
        if (adminEmail == null || adminEmail.isBlank()) {
            log.warn("slack.admin-email não configurado: nenhum convite enviado para o canal {}. Defina SLACK_ADMIN_EMAIL para convidar o admin.", channelName);
        } else {
            try {
                String userId = slackClient.lookupUserByEmail(adminEmail.trim());
                log.info("Lookup por e-mail ok: {} -> userId={}", adminEmail, userId);
                slackClient.inviteToChannel(channelId, userId);
                log.info("Convite enviado: admin {} ({}) adicionado ao canal {}", adminEmail, userId, channelName);
            } catch (SlackClientException e) {
                if (e.getMessage() != null && e.getMessage().contains(ALREADY_IN_CHANNEL)) {
                    log.info("Admin {} já está no canal {}", adminEmail, channelName);
                } else if (e.getMessage() != null && (e.getMessage().contains("users_not_found") || e.getMessage().contains("user_not_found"))) {
                    log.warn("Convite falhou (users_not_found) para {} no canal {}. Erro: {}. Canal criado; adicione o usuário manualmente ou confira o e-mail em slack.admin-email.", adminEmail, channelName, e.getMessage());
                } else {
                    log.error("Falha ao convidar {} para o canal {}: {}", adminEmail, channelName, e.getMessage());
                    throw e;
                }
            }
        }
        return channelId;
    }
}
