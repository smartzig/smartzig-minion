package com.smartzig.minion.messaging.api;

/**
 * Gateway de mensagens para o Slack: apenas envio, atualização e repasse de interações.
 * Sem regras de negócio; retry e tratamento de erro são responsabilidade da implementação.
 * <p>
 * Contrato de erros: {@link #send(SendMessageCommand)} não lança exceção; retorna {@link SendMessageResult} com
 * {@code ok=false} e {@code error} preenchido em falha. {@link #handleInteraction(String)} registra um log único
 * por processo (sucesso ou erro) e não propaga exceção (falhas ao postar no response_url são apenas logadas).
 */
public interface SlackMessageGateway {

    /**
     * Envia uma mensagem (canal + texto + blocos). Em falha não lança; retorna {@link SendMessageResult} com ok=false.
     */
    SendMessageResult send(SendMessageCommand command);

    /**
     * Atualiza uma mensagem existente (canal + ts) com novo texto. Falhas são tratadas internamente (best-effort).
     */
    void updateMessage(String channelId, String messageTs, String newText);

    /**
     * Processa payload de interação (block_actions): extrai contexto, chama o resolver e envia a resposta ao response_url.
     * Um único log por invocação (sucesso ou erro). Não propaga exceção.
     */
    void handleInteraction(String payloadJson);

    /**
     * Resultado do envio (para o chamador persistir launch ou armazenar channel/ts).
     */
    record SendMessageResult(String channelId, String messageTs, boolean ok, String error) {
        public static SendMessageResult success(String channelId, String messageTs) {
            return new SendMessageResult(channelId, messageTs, true, null);
        }

        public static SendMessageResult failure(String error) {
            return new SendMessageResult(null, null, false, error);
        }
    }
}
