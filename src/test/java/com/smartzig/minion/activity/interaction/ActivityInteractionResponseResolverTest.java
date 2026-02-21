package com.smartzig.minion.activity.interaction;

import com.smartzig.minion.config.SlackProperties;
import com.smartzig.minion.domain.activity.Activity;
import com.smartzig.minion.domain.activity.AnswerType;
import com.smartzig.minion.domain.activity.DsType;
import com.smartzig.minion.messaging.api.InteractionContext;
import com.smartzig.minion.messaging.api.InteractionResponse;
import com.smartzig.minion.repository.ActivityDefinitionSource;
import com.smartzig.minion.services.ActivityLaunchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Verifica que o resolver devolve a frase correta para cada action_id (water_*, meeting_*).
 */
@ExtendWith(MockitoExtension.class)
class ActivityInteractionResponseResolverTest {

    @Mock
    private ActivityDefinitionSource activityDefinitionSource;

    @Mock
    private ActivityLaunchService activityLaunchService;

    private SlackProperties slackProperties;
    private ActivityInteractionResponseResolver resolver;

    @BeforeEach
    void setUp() {
        slackProperties = new SlackProperties();
        resolver = new ActivityInteractionResponseResolver(activityDefinitionSource, activityLaunchService, slackProperties);
    }

    @Test
    void water_yes_returns_phrase_from_askFlows() {
        when(activityDefinitionSource.findByActionIdPrefix("water")).thenReturn(Optional.empty());
        Optional<InteractionResponse> out = resolver.resolve(context("water_yes"));
        assertThat(out).isPresent();
        assertThat(out.get().text()).contains("Ótimo! Plantinha agradece.");
    }

    @Test
    void water_no_returns_fallback_phrase() {
        when(activityDefinitionSource.findByActionIdPrefix("water")).thenReturn(Optional.empty());
        Optional<InteractionResponse> out = resolver.resolve(context("water_no"));
        assertThat(out).isPresent();
        assertThat(out.get().text()).contains("não esqueça de regar");
    }

    @Test
    void meeting_yes_returns_fallback_phrase() {
        when(activityDefinitionSource.findByActionIdPrefix("meeting")).thenReturn(Optional.empty());
        Optional<InteractionResponse> out = resolver.resolve(context("meeting_yes"));
        assertThat(out).isPresent();
        assertThat(out.get().text()).isEqualTo("Ótimo!");
    }

    @Test
    void activity_from_source_overrides_fallback() {
        Activity a = new Activity(1, "Label", DsType.HOME, "", 60, "", AnswerType.YES_NO_POSTPONE,
                "water", "Resposta Sim", "Resposta Não", "Resposta Postergar", false, "");
        when(activityDefinitionSource.findByActionIdPrefix("water")).thenReturn(Optional.of(a));
        Optional<InteractionResponse> out = resolver.resolve(context("water_yes"));
        assertThat(out).isPresent();
        assertThat(out.get().text()).isEqualTo("Resposta Sim");
    }

    private static InteractionContext context(String actionId) {
        return new InteractionContext(
                "https://hooks.slack.com/actions/xxx",
                actionId,
                "C123",
                "123.456",
                "U789"
        );
    }
}
