package com.danieloliveira.orderalexa.handlers;

import com.amazon.ask.dispatcher.request.handler.HandlerInput;
import com.amazon.ask.dispatcher.request.handler.RequestHandler;
import com.amazon.ask.model.Response;

import java.util.Optional;

import static com.amazon.ask.request.Predicates.intentName;

/**
 * Ajuda ("Alexa, ajuda"): explica o que a skill sabe responder.
 */
public class HelpIntentHandler implements RequestHandler {

    @Override
    public boolean canHandle(HandlerInput input) {
        return input.matches(intentName("AMAZON.HelpIntent"));
    }

    @Override
    public Optional<Response> handle(HandlerInput input) {
        String speech = "Eu posso te contar sobre os pedidos pendentes, com os nomes de hoje e o que precisa ser produzido. "
                + "Pergunte, por exemplo: quantos pedidos estão pendentes?";
        String reprompt = "Pergunte: quantos pedidos estão pendentes?";

        return input.getResponseBuilder()
                .withSpeech(speech)
                .withReprompt(reprompt)
                .withShouldEndSession(false)
                .build();
    }
}