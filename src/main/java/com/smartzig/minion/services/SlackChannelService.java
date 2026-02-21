package com.smartzig.minion.services;

/**
 * Operações de canal Slack: criar canal e garantir que o admin esteja como membro (e owner quando aplicável).
 */
public interface SlackChannelService {

    /**
     * Garante que existe um canal com o nome indicado e que o admin (por e-mail) está no canal.
     * Cria o canal se não existir; convida o admin se configurado.
     * Retorna o ID do canal para envio de mensagens.
     *
     * @param channelName nome do canal (ex.: meeting-tomorrow)
     * @param adminEmail  e-mail do admin a ser adicionado (ex.: seu-email@exemplo.com); se vazio, só cria o canal
     * @return id do canal (ex.: C01234ABCD)
     */
    String ensureChannelWithAdmin(String channelName, String adminEmail);
}
