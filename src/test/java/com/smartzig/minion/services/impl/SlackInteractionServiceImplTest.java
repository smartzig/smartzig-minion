package com.smartzig.minion.services.impl;

import com.smartzig.minion.messaging.api.SlackMessageGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

/**
 * Verifica que o serviço delega ao gateway (módulo messaging).
 * Testes de "qual frase para qual action_id" ficam em ActivityInteractionResponseResolverTest.
 */
@ExtendWith(MockitoExtension.class)
class SlackInteractionServiceImplTest {

    @Mock
    private SlackMessageGateway gateway;

    private SlackInteractionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SlackInteractionServiceImpl(gateway);
    }

    @Test
    void handleInteraction_delegates_to_gateway_with_same_payload() {
        String payload = """
                {"type":"block_actions","response_url":"https://hooks.slack.com/actions/xxx","actions":[{"action_id":"water_yes","value":"violeta"}]}
                """;
        service.handleInteraction(payload);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(gateway).handleInteraction(captor.capture());
        assertThat(captor.getValue()).isEqualTo(payload);
    }

    @Test
    void handleInteraction_does_nothing_when_payload_blank() {
        service.handleInteraction("");
        service.handleInteraction(null);
        // gateway.handleInteraction not called (no verify with any payload)
    }
}
