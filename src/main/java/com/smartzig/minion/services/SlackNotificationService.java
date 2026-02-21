package com.smartzig.minion.services;

import com.smartzig.minion.vo.slack.SlackApiMessageRequestVo;
import com.smartzig.minion.vo.slack.SlackApiResponseVo;
import com.smartzig.minion.vo.slack.SlackWebhookPayloadVo;

import java.util.List;

/**
 * Serviço de notificação para Slack: envio para múltiplos canais (API e/ou webhooks).
 */
public interface SlackNotificationService {

    /**
     * Envia mensagem para um canal via Slack API (chat.postMessage).
     */
    SlackApiResponseVo sendToChannel(SlackApiMessageRequestVo request);

    /**
     * Envia o mesmo texto para vários canais via API.
     */
    List<SlackApiResponseVo> sendToChannels(String text, List<String> channelIds);

    /**
     * Envia payload para um webhook identificado por chave (ex: config slack.webhooks.plant-routine).
     */
    void sendToWebhook(String webhookKey, SlackWebhookPayloadVo payload);

    /**
     * Envia texto simples para um webhook por chave.
     */
    void sendTextToWebhook(String webhookKey, String text);
}
