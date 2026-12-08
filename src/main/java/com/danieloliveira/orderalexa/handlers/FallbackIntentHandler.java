package com.danieloliveira.orderalexa.handlers;

import com.amazon.ask.dispatcher.request.handler.HandlerInput;
import com.amazon.ask.dispatcher.request.handler.RequestHandler;
import com.amazon.ask.model.Response;

import java.util.Optional;

import static com.amazon.ask.request.Predicates.intentName;

/**
 * Frase que a Alexa não soube associar a nenhuma intent da skill.
 */
public class FallbackIntentHandler implements RequestHandler {

    @Override
    public boolean canHandle(HandlerInput input) {
        return input.matches(intentName("AMAZON.FallbackIntent"));
    }

    @Override
    public Optional<Response> handle(HandlerInput input) {
        return input.getResponseBuilder()
                .withSpeech("Desculpe, não entendi. Você pode perguntar: quantos pedidos estão pendentes?")
                .withReprompt("Pergunte: quantos pedidos estão pendentes?")
                .withShouldEndSession(false)
                .build();
    }
}