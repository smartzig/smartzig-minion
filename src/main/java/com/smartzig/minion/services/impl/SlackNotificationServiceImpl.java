package com.smartzig.minion.services.impl;

import com.smartzig.minion.config.SlackProperties;
import com.smartzig.minion.exceptions.SlackClientException;
import com.smartzig.minion.rest.SlackClient;
import com.smartzig.minion.services.SlackNotificationService;
import com.smartzig.minion.vo.slack.SlackApiMessageRequestVo;
import com.smartzig.minion.vo.slack.SlackApiResponseVo;
import com.smartzig.minion.vo.slack.SlackWebhookPayloadVo;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Service
public class SlackNotificationServiceImpl implements SlackNotificationService {

    private final SlackClient slackClient;
    private final SlackProperties slackProperties;
    private final Executor asyncExecutor;

    public SlackNotificationServiceImpl(SlackClient slackClient, SlackProperties slackProperties,
                                        @Qualifier("asyncExecutor") Executor asyncExecutor) {
        this.slackClient = slackClient;
        this.slackProperties = slackProperties;
        this.asyncExecutor = asyncExecutor;
    }

    @Override
    public SlackApiResponseVo sendToChannel(SlackApiMessageRequestVo request) {
        return slackClient.postMessage(request);
    }

    @Override
    public List<SlackApiResponseVo> sendToChannels(String text, List<String> channelIds) {
        if (channelIds == null || channelIds.isEmpty()) {
            return List.of();
        }
        List<CompletableFuture<SlackApiResponseVo>> futures = channelIds.stream()
                .map(channelId -> CompletableFuture.supplyAsync(() -> {
                    SlackApiMessageRequestVo req = new SlackApiMessageRequestVo(
                            channelId, text, null, null, null, null, null, null, null);
                    return slackClient.postMessage(req);
                }, asyncExecutor))
                .toList();
        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
        return futures.stream().map(CompletableFuture::join).toList();
    }

    @Override
    public void sendToWebhook(String webhookKey, SlackWebhookPayloadVo payload) {
        String url = resolveWebhookUrl(webhookKey);
        slackClient.sendToWebhook(url, payload);
    }

    @Override
    public void sendTextToWebhook(String webhookKey, String text) {
        SlackWebhookPayloadVo payload = new SlackWebhookPayloadVo(text, null, null);
        sendToWebhook(webhookKey, payload);
    }

    private String resolveWebhookUrl(String webhookKey) {
        if (webhookKey == null || webhookKey.isBlank()) {
            throw new SlackClientException("SLACK_WEBHOOK_KEY_MISSING", "Webhook key is required");
        }
        String url = slackProperties.getWebhooks().get(webhookKey);
        if (url == null || url.isBlank()) {
            throw new SlackClientException("SLACK_WEBHOOK_NOT_FOUND", "No webhook configured for key: " + webhookKey);
        }
        return url;
    }
}
