package com.smartzig.minion.messaging.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartzig.minion.exceptions.SlackClientException;
import com.smartzig.minion.messaging.api.InteractionContext;
import com.smartzig.minion.messaging.api.InteractionResponse;
import com.smartzig.minion.messaging.api.InteractionResponseResolver;
import com.smartzig.minion.messaging.api.SendMessageCommand;
import com.smartzig.minion.messaging.api.SlackMessageGateway;
import com.smartzig.minion.rest.SlackClient;
import com.smartzig.minion.vo.slack.SlackApiMessageRequestVo;
import com.smartzig.minion.vo.slack.SlackApiResponseVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Gateway de mensagens Slack: só repasse, retry e envio.
 * Não contém regras de negócio; o resolver (módulo de atividades) devolve o texto da resposta.
 * <p>
 * Logging: exatamente um log por processo de interação (sucesso ou erro), ao final do tratamento.
 */
@Component
public class SlackMessageGatewayImpl implements SlackMessageGateway {

    private static final Logger log = LoggerFactory.getLogger(SlackMessageGatewayImpl.class);
    private static final String TYPE_BLOCK_ACTIONS = "block_actions";
    private static final Duration RESPONSE_URL_TIMEOUT = Duration.ofSeconds(10);

    private final SlackClient slackClient;
    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final InteractionResponseResolver resolver;

    public SlackMessageGatewayImpl(SlackClient slackClient, WebClient webClient, ObjectMapper objectMapper,
                                   InteractionResponseResolver resolver) {
        this.slackClient = slackClient;
        this.webClient = webClient;
        this.objectMapper = objectMapper;
        this.resolver = resolver;
    }

    @Override
    public SendMessageResult send(SendMessageCommand command) {
        if (command == null || command.channelId() == null || command.channelId().isBlank()) {
            return SendMessageResult.failure("channelId required");
        }
        String text = command.fallbackText() != null ? command.fallbackText() : "";
        SlackApiMessageRequestVo request = new SlackApiMessageRequestVo(
                command.channelId(),
                text,
                command.blocks(),
                command.threadTs(),
                null, null, null, null, null
        );
        try {
            SlackApiResponseVo response = slackClient.postMessage(request);
            return SendMessageResult.success(
                    response.channel() != null ? response.channel() : command.channelId(),
                    response.ts()
            );
        } catch (SlackClientException e) {
            return SendMessageResult.failure(e.getMessage());
        }
    }

    @Override
    public void updateMessage(String channelId, String messageTs, String newText) {
        if (channelId == null || messageTs == null || newText == null) return;
        try {
            slackClient.updateMessage(channelId, messageTs, newText);
        } catch (Exception e) {
            log.debug("Update message failed: {}", e.getMessage());
        }
    }

    /**
     * Processa uma interação (block_actions). Um único log ao final: sucesso (outcome=sent|ignored|unknown_action|missing_response_url|no_actions) ou erro.
     */
    @Override
    public void handleInteraction(String payloadJson) {
        if (payloadJson == null || payloadJson.isBlank()) return;
        String actionId = null;
        String type = null;
        try {
            Map<String, Object> payload = objectMapper.readValue(payloadJson, new TypeReference<>() {});
            type = (String) payload.get("type");
            if (!TYPE_BLOCK_ACTIONS.equals(type)) {
                log.info("Interaction handled: type={}, outcome=ignored", type);
                return;
            }

            String responseUrl = (String) payload.get("response_url");
            if (responseUrl == null || responseUrl.isBlank()) {
                log.info("Interaction handled: outcome=missing_response_url");
                return;
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> actions = (List<Map<String, Object>>) payload.get("actions");
            if (actions == null || actions.isEmpty()) {
                log.info("Interaction handled: outcome=no_actions");
                return;
            }

            actionId = (String) actions.get(0).get("action_id");
            InteractionContext context = new InteractionContext(
                    responseUrl,
                    actionId,
                    extractChannelId(payload),
                    extractMessageTs(payload),
                    extractUserId(payload)
            );

            Optional<InteractionResponse> responseOpt = resolver.resolve(context);
            if (responseOpt.isEmpty()) {
                log.info("Interaction handled: action_id={}, outcome=unknown_action", actionId);
                return;
            }

            InteractionResponse response = responseOpt.get();
            postToResponseUrl(responseUrl, response.text(), response.replaceOriginal());
            log.info("Interaction handled: action_id={}, outcome=sent", actionId);
        } catch (Exception e) {
            log.error("Interaction failed: action_id={}, error={}", actionId, e.getMessage());
        }
    }

    private void postToResponseUrl(String responseUrl, String text, boolean replaceOriginal) {
        Map<String, Object> body = Map.of("text", text != null ? text : "", "replace_original", replaceOriginal);
        String bodyJson;
        try {
            bodyJson = objectMapper.writeValueAsString(body);
        } catch (Exception ex) {
            throw new RuntimeException("Failed to serialize response body", ex);
        }
        try {
            webClient.post()
                    .uri(responseUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(bodyJson)
                    .retrieve()
                    .toBodilessEntity()
                    .block(RESPONSE_URL_TIMEOUT);
        } catch (Exception e) {
            log.error("Failed to post to response_url: {} - {}", e.getClass().getSimpleName(), e.getMessage());
            throw e;
        }
    }

    private static String extractChannelId(Map<String, Object> payload) {
        Object ch = payload.get("channel");
        if (ch instanceof Map<?, ?> m) {
            Object id = ((Map<?, ?>) m).get("id");
            return id != null ? id.toString() : null;
        }
        return null;
    }

    private static String extractMessageTs(Map<String, Object> payload) {
        Object msg = payload.get("message");
        if (msg instanceof Map<?, ?> m) {
            Object ts = ((Map<?, ?>) m).get("ts");
            return ts != null ? ts.toString() : null;
        }
        return null;
    }

    private static String extractUserId(Map<String, Object> payload) {
        Object user = payload.get("user");
        if (user instanceof Map<?, ?> m) {
            Object id = ((Map<?, ?>) m).get("id");
            return id != null ? id.toString() : null;
        }
        return null;
    }
}
