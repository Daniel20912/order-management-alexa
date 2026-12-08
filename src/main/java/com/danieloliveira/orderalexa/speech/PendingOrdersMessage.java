package com.danieloliveira.orderalexa.speech;

/**
 * Resultado da formatação: o texto falado e o cartão exibido no app da Alexa.
 *
 * @param speech      texto falado (já seguro para SSML)
 * @param cardTitle   título do cartão
 * @param cardContent conteúdo detalhado do cartão; null quando não há nada a detalhar
 */
public record PendingOrdersMessage(String speech, String cardTitle, String cardContent) {
}