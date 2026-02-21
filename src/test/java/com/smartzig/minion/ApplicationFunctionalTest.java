package com.smartzig.minion;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes funcionais: sobe a aplicação e valida endpoints Slack e comportamento do sistema.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApplicationFunctionalTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void contextLoads() {
        assertThat(restTemplate).isNotNull();
    }

    @Test
    void slack_events_url_verification_returns_challenge() {
        String url = "http://localhost:" + port + "/slack/events";
        String body = """
                {"type":"url_verification","challenge":"challenge-from-slack-123","token":"optional"}
                """;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(body, headers),
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("challenge-from-slack-123");
    }

    @Test
    void slack_events_event_callback_returns_200() {
        String url = "http://localhost:" + port + "/slack/events";
        String body = """
                {
                  "type": "event_callback",
                  "event": {
                    "type": "message",
                    "user": "U123",
                    "channel": "C123",
                    "text": "hello"
                  }
                }
                """;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(body, headers),
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void slack_commands_returns_200() {
        String url = "http://localhost:" + port + "/slack/commands";

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("token", "test-token");
        form.add("team_id", "T123");
        form.add("channel_id", "C123");
        form.add("user_id", "U123");
        form.add("command", "/plant");
        form.add("text", "status");
        form.add("response_url", "https://hooks.slack.com/");
        form.add("trigger_id", "trigger-1");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        ResponseEntity<String> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(form, headers),
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void slack_send_message_channel_in_path_returns_200_or_503() {
        String url = "http://localhost:" + port + "/api/slack/channels/water-plants/messages";
        String body = "{\"text\":\"Test from functional test\"}";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(body, headers),
                String.class
        );

        // 200 se Slack configurado; 502/503 se token inválido ou não configurado
        assertThat(response.getStatusCode()).isIn(HttpStatus.OK, HttpStatus.BAD_GATEWAY, HttpStatus.SERVICE_UNAVAILABLE);
        if (response.getStatusCode() == HttpStatus.OK) {
            assertThat(response.getBody()).contains("sent");
            assertThat(response.getBody()).contains("channel");
        }
    }

    @Test
    void slack_interactions_accepts_payload_returns_200_ok() {
        String url = "http://localhost:" + port + "/slack/interactions";
        // Payload mínimo: type block_actions, response_url, actions com action_id
        String payload = """
                {"type":"block_actions","response_url":"https://hooks.slack.com/actions/xxx","actions":[{"action_id":"water_yes","value":"violeta"}]}
                """;

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("payload", payload);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        ResponseEntity<String> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(form, headers),
                String.class
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void slack_ask_meeting_tomorrow_returns_200_or_503() {
        String url = "http://localhost:" + port + "/api/slack/messages/ask-meeting-tomorrow";
        String body = "{}";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(body, headers),
                String.class
        );

        // 200 se Slack configurado e API ok; 503 se token ausente; 502 se token presente mas API falhou (ex.: escopos)
        assertThat(response.getStatusCode()).isIn(HttpStatus.OK, HttpStatus.SERVICE_UNAVAILABLE, HttpStatus.BAD_GATEWAY);
        if (response.getStatusCode() == HttpStatus.OK) {
            assertThat(response.getBody()).contains("sent");
        }
    }

    @Test
    void slack_events_empty_body_returns_400() {
        String url = "http://localhost:" + port + "/slack/events";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>("null", headers),
                String.class
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
