package com.smartzig.minion.rest;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartzig.minion.config.SlackProperties;
import com.smartzig.minion.exceptions.SlackClientException;
import com.smartzig.minion.vo.slack.SlackApiMessageRequestVo;
import com.smartzig.minion.vo.slack.SlackApiResponseVo;
import com.smartzig.minion.vo.slack.SlackWebhookPayloadVo;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Cliente HTTP para Slack: Incoming Webhook e API (chat.postMessage, conversations.*, users.lookupByEmail).
 * Múltiplos canais via API com bot token; webhooks opcionais por identificador.
 */
@Component
public class SlackClient {

    private static final String CHAT_POST_MESSAGE = "chat.postMessage";
    private static final String CHAT_UPDATE = "chat.update";
    private static final String CONVERSATIONS_CREATE = "conversations.create";
    private static final String CONVERSATIONS_LIST = "conversations.list";
    private static final String CONVERSATIONS_INVITE = "conversations.invite";
    private static final String USERS_LOOKUP_BY_EMAIL = "users.lookupByEmail";
    private static final String USERS_LIST = "users.list";
    private static final String USERS_INFO = "users.info";
    private static final String NAME_TAKEN = "name_taken";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private final WebClient webClient;
    private final SlackProperties slackProperties;
    private final ObjectMapper objectMapper;

    public SlackClient(WebClient webClient, SlackProperties slackProperties, ObjectMapper objectMapper) {
        this.webClient = webClient;
        this.slackProperties = slackProperties;
        this.objectMapper = objectMapper;
    }

    /**
     * Envia mensagem via Incoming Webhook (URL específica do canal).
     */
    public void sendToWebhook(String webhookUrl, SlackWebhookPayloadVo payload) {
        if (webhookUrl == null || webhookUrl.isBlank()) {
            throw new SlackClientException("SLACK_WEBHOOK_MISSING", "Webhook URL is required");
        }
        String body;
        try {
            body = objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new SlackClientException("SLACK_SERIALIZATION", "Failed to serialize webhook payload", e);
        }
        try {
            webClient.post()
                    .uri(webhookUrl)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(body)
                    .retrieve()
                    .toBodilessEntity()
                    .block(REQUEST_TIMEOUT);
        } catch (WebClientResponseException e) {
            throw new SlackClientException(
                    "SLACK_WEBHOOK_ERROR",
                    "Webhook returned " + e.getStatusCode() + ": " + e.getResponseBodyAsString(),
                    e
            );
        } catch (Exception e) {
            throw new SlackClientException("SLACK_NETWORK_ERROR", "Webhook request failed: " + e.getMessage(), e);
        }
    }

    /**
     * Envia mensagem para um canal via Slack API (chat.postMessage).
     * Requer slack.api.bot-token configurado.
     */
    public SlackApiResponseVo postMessage(SlackApiMessageRequestVo request) {
        String token = slackProperties.getApi().getBotToken();
        if (token == null || token.isBlank()) {
            throw new SlackClientException("SLACK_TOKEN_MISSING", "Slack bot token is not configured");
        }
        String baseUrl = slackProperties.getApi().getBaseUrl();
        String url = baseUrl.endsWith("/") ? baseUrl + CHAT_POST_MESSAGE : baseUrl + "/" + CHAT_POST_MESSAGE;

        try {
            SlackApiResponseVo response = webClient.post()
                    .uri(url)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(SlackApiResponseVo.class)
                    .block(REQUEST_TIMEOUT);

            if (response == null || !response.ok()) {
                throw new SlackClientException(
                        "SLACK_API_ERROR",
                        response != null && response.error() != null ? response.error() : "API returned ok=false"
                );
            }
            return response;
        } catch (WebClientResponseException e) {
            String errorBody = e.getResponseBodyAsString();
            String code = e.getStatusCode() == HttpStatus.UNAUTHORIZED ? "SLACK_UNAUTHORIZED" : "SLACK_API_ERROR";
            throw new SlackClientException(code, "Slack API error: " + errorBody, e);
        } catch (SlackClientException e) {
            throw e;
        } catch (Exception e) {
            throw new SlackClientException("SLACK_NETWORK_ERROR", "Slack API request failed: " + e.getMessage(), e);
        }
    }

    /**
     * Atualiza uma mensagem existente (chat.update). Usado para expirar a tarefa anterior ao enviar nova com o mesmo taskId.
     */
    public void updateMessage(String channel, String ts, String text) {
        String token = slackProperties.getApi().getBotToken();
        if (token == null || token.isBlank()) {
            throw new SlackClientException("SLACK_TOKEN_MISSING", "Slack bot token is not configured");
        }
        String baseUrl = slackProperties.getApi().getBaseUrl();
        String url = baseUrl.endsWith("/") ? baseUrl + CHAT_UPDATE : baseUrl + "/" + CHAT_UPDATE;

        Map<String, String> body = Map.of("channel", channel, "ts", ts, "text", text);
        try {
            var response = webClient.post()
                    .uri(url)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(SlackApiResponseVo.class)
                    .block(REQUEST_TIMEOUT);

            if (response == null || !response.ok()) {
                throw new SlackClientException(
                        "SLACK_API_ERROR",
                        response != null && response.error() != null ? response.error() : "chat.update returned ok=false"
                );
            }
        } catch (WebClientResponseException e) {
            throw new SlackClientException("SLACK_API_ERROR", "chat.update error: " + e.getResponseBodyAsString(), e);
        } catch (SlackClientException e) {
            throw e;
        } catch (Exception e) {
            throw new SlackClientException("SLACK_NETWORK_ERROR", "chat.update failed: " + e.getMessage(), e);
        }
    }

    /**
     * Cria um canal público (conversations.create). Se o nome já existir (name_taken), busca o id via conversations.list.
     * Requer scope channels:manage (e channels:read para fallback).
     */
    public String createChannelOrGetId(String name) {
        String token = slackProperties.getApi().getBotToken();
        if (token == null || token.isBlank()) {
            throw new SlackClientException("SLACK_TOKEN_MISSING", "Slack bot token is not configured");
        }
        String baseUrl = slackProperties.getApi().getBaseUrl();
        String createUrl = baseUrl.endsWith("/") ? baseUrl + CONVERSATIONS_CREATE : baseUrl + "/" + CONVERSATIONS_CREATE;
        Map<String, String> body = Map.of("name", name != null ? name : "channel");

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = webClient.post()
                    .uri(createUrl)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block(REQUEST_TIMEOUT);

            if (response != null && Boolean.TRUE.equals(response.get("ok"))) {
                @SuppressWarnings("unchecked")
                Map<String, Object> channel = (Map<String, Object>) response.get("channel");
                if (channel != null && channel.get("id") != null) {
                    return channel.get("id").toString();
                }
            }
            if (response != null && NAME_TAKEN.equals(response.get("error"))) {
                return findChannelIdByName(name);
            }
            throw new SlackClientException(
                    "SLACK_API_ERROR",
                    response != null && response.get("error") != null ? response.get("error").toString() : "conversations.create failed"
            );
        } catch (WebClientResponseException e) {
            String bodyStr = e.getResponseBodyAsString();
            if (bodyStr != null && bodyStr.contains(NAME_TAKEN)) {
                return findChannelIdByName(name);
            }
            throw new SlackClientException("SLACK_API_ERROR", "conversations.create: " + bodyStr, e);
        }
    }

    private String findChannelIdByName(String name) {
        String token = slackProperties.getApi().getBotToken();
        String baseUrl = slackProperties.getApi().getBaseUrl();
        String listUrl = baseUrl.endsWith("/") ? baseUrl + CONVERSATIONS_LIST : baseUrl + "/" + CONVERSATIONS_LIST;
        String uri = listUrl + "?limit=200&exclude_archived=true&types=public_channel";

        @SuppressWarnings("unchecked")
        Map<String, Object> response = webClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .bodyToMono(Map.class)
                .block(REQUEST_TIMEOUT);

        if (response == null || !Boolean.TRUE.equals(response.get("ok"))) {
            throw new SlackClientException("SLACK_API_ERROR", "conversations.list failed or channel not found");
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> channels = (List<Map<String, Object>>) response.get("channels");
        if (channels != null) {
            for (Map<String, Object> ch : channels) {
                if (name.equals(ch.get("name"))) {
                    Object id = ch.get("id");
                    return id != null ? id.toString() : null;
                }
            }
        }
        throw new SlackClientException("SLACK_API_ERROR", "Channel not found: " + name);
    }

    /**
     * Retorna o user id do workspace pelo e-mail (users.lookupByEmail). Requer scope users:read.email.
     */
    public String lookupUserByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new SlackClientException("SLACK_INVALID_EMAIL", "Email is required");
        }
        String token = slackProperties.getApi().getBotToken();
        if (token == null || token.isBlank()) {
            throw new SlackClientException("SLACK_TOKEN_MISSING", "Slack bot token is not configured");
        }
        String baseUrl = slackProperties.getApi().getBaseUrl();
        String url = baseUrl.endsWith("/") ? baseUrl + USERS_LOOKUP_BY_EMAIL : baseUrl + "/" + USERS_LOOKUP_BY_EMAIL;
        String uri = url + "?email=" + java.net.URLEncoder.encode(email, java.nio.charset.StandardCharsets.UTF_8);

        @SuppressWarnings("unchecked")
        Map<String, Object> response = webClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .bodyToMono(Map.class)
                .block(REQUEST_TIMEOUT);

        if (response == null || !Boolean.TRUE.equals(response.get("ok"))) {
            throw new SlackClientException(
                    "SLACK_API_ERROR",
                    response != null && response.get("error") != null ? response.get("error").toString() : "users.lookupByEmail failed"
            );
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) response.get("user");
        if (user == null || user.get("id") == null) {
            throw new SlackClientException("SLACK_API_ERROR", "User not found for email: " + email);
        }
        return user.get("id").toString();
    }

    /**
     * Convida um usuário ao canal (conversations.invite). O bot deve já ser membro. Requer scope channels:manage.
     * Usa force=true para que, se um ID falhar, o Slack ainda tente convidar (e devolva detalhes em response_metadata).
     */
    public void inviteToChannel(String channelId, String userId) {
        if (channelId == null || channelId.isBlank() || userId == null || userId.isBlank()) {
            throw new SlackClientException("SLACK_INVALID_ARGS", "channelId and userId are required");
        }
        String token = slackProperties.getApi().getBotToken();
        if (token == null || token.isBlank()) {
            throw new SlackClientException("SLACK_TOKEN_MISSING", "Slack bot token is not configured");
        }
        String baseUrl = slackProperties.getApi().getBaseUrl();
        String inviteUrl = baseUrl.endsWith("/") ? baseUrl + CONVERSATIONS_INVITE : baseUrl + "/" + CONVERSATIONS_INVITE;
        Map<String, Object> body = Map.of(
                "channel", channelId,
                "users", userId,
                "force", true
        );

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = webClient.post()
                    .uri(inviteUrl)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block(REQUEST_TIMEOUT);

            if (response == null || !Boolean.TRUE.equals(response.get("ok"))) {
                String err = response != null && response.get("error") != null ? response.get("error").toString() : "invite failed";
                throw new SlackClientException("SLACK_API_ERROR", "conversations.invite: " + err);
            }
        } catch (WebClientResponseException e) {
            throw new SlackClientException("SLACK_API_ERROR", "conversations.invite: " + e.getResponseBodyAsString(), e);
        }
    }

    /**
     * Retorna o e-mail do usuário pelo id (users.info). Requer scope users:read.email.
     */
    public Optional<String> getUserEmail(String userId) {
        if (userId == null || userId.isBlank()) return Optional.empty();
        String token = slackProperties.getApi().getBotToken();
        if (token == null || token.isBlank()) return Optional.empty();
        String baseUrl = slackProperties.getApi().getBaseUrl();
        String url = baseUrl.endsWith("/") ? baseUrl + USERS_INFO : baseUrl + "/" + USERS_INFO;
        String uri = url + "?user=" + userId;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = webClient.get()
                    .uri(uri)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block(REQUEST_TIMEOUT);
            if (response == null || !Boolean.TRUE.equals(response.get("ok"))) return Optional.empty();
            @SuppressWarnings("unchecked")
            Map<String, Object> user = (Map<String, Object>) response.get("user");
            if (user == null || !(user.get("profile") instanceof Map<?, ?> profile)) return Optional.empty();
            Object e = ((Map<?, ?>) profile).get("email");
            return e != null && !e.toString().isBlank() ? Optional.of(e.toString()) : Optional.empty();
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /**
     * Lista usuários do workspace (users.list). Requer scope users:read (e users:read.email para ver e-mail).
     * Retorna lista de mapas com id, name, real_name, email (email vazio se sem scope).
     */
    public List<Map<String, String>> listUsers() {
        String token = slackProperties.getApi().getBotToken();
        if (token == null || token.isBlank()) {
            throw new SlackClientException("SLACK_TOKEN_MISSING", "Slack bot token is not configured");
        }
        String baseUrl = slackProperties.getApi().getBaseUrl();
        String url = baseUrl.endsWith("/") ? baseUrl + USERS_LIST : baseUrl + "/" + USERS_LIST;
        String uri = url + "?limit=100";

        @SuppressWarnings("unchecked")
        Map<String, Object> response = webClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .bodyToMono(Map.class)
                .block(REQUEST_TIMEOUT);

        if (response == null || !Boolean.TRUE.equals(response.get("ok"))) {
            throw new SlackClientException(
                    "SLACK_API_ERROR",
                    response != null && response.get("error") != null ? response.get("error").toString() : "users.list failed"
            );
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> members = (List<Map<String, Object>>) response.get("members");
        if (members == null) {
            return List.of();
        }
        return members.stream()
                .filter(m -> !Boolean.TRUE.equals(m.get("is_bot")) && !Boolean.TRUE.equals(m.get("deleted")))
                .map(m -> {
                    String id = m.get("id") != null ? m.get("id").toString() : "";
                    String name = m.get("name") != null ? m.get("name").toString() : "";
                    String realName = m.get("real_name") != null ? m.get("real_name").toString() : "";
                    String email = "";
                    if (m.get("profile") instanceof Map<?, ?> profile) {
                        Object e = ((Map<?, ?>) profile).get("email");
                        if (e != null) email = e.toString();
                    }
                    return Map.<String, String>of(
                            "id", id,
                            "name", name,
                            "real_name", realName,
                            "email", email != null ? email : ""
                    );
                })
                .toList();
    }
}
