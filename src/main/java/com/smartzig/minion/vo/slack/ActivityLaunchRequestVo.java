package com.smartzig.minion.vo.slack;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Request único para lançar qualquer atividade com answer type {@link com.smartzig.minion.domain.activity.AnswerType#YES_NO_POSTPONE}.
 * Usado por ask-water, ask-meeting-tomorrow, POST /api/activities/{id}/launch, e qualquer outra atividade desse tipo.
 * <p>
 * params substitui os placeholders {0}, {1}, … no label da atividade (ex.: ask-water usa params[0] como nome da planta).
 */
@Schema(description = "Request para lançar atividade com botões Sim, Não, Postergar (YES_NO_POSTPONE)")
public record ActivityLaunchRequestVo(
    @Schema(description = "ID da tarefa. Nova ação com o mesmo id expira a anterior (substitui a mensagem no Slack).")
    String taskId,
    @Schema(description = "Valores para os placeholders {0}, {1}… no label da atividade. Ex.: ask-water usa params[0] = nome da planta.")
    List<String> params
) {
    public ActivityLaunchRequestVo() {
        this(null, null);
    }

    public ActivityLaunchRequestVo(String taskId) {
        this(taskId, null);
    }

    /** Primeiro parâmetro (ex.: nome da planta em ask-water). */
    public String firstParam() {
        return (params != null && !params.isEmpty() && params.get(0) != null) ? params.get(0) : null;
    }
}
