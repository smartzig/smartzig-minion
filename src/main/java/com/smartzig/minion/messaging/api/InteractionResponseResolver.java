package com.smartzig.minion.messaging.api;

import java.util.Optional;

/**
 * Resolve "o que responder" para uma interação Slack (clique em botão).
 * Implementado pelo módulo de atividades. O gateway chama e envia o texto devolvido.
 * Efeitos colaterais (ex.: persistir quem clicou) ficam dentro do resolver.
 */
public interface InteractionResponseResolver {

    /**
     * Dado o contexto da interação, devolve o texto (e replace_original) a enviar ao Slack.
     * Se vazio, o gateway não envia nada (action_id desconhecido).
     */
    Optional<InteractionResponse> resolve(InteractionContext context);
}
