package com.danieloliveira.orderalexa.handlers;

import com.amazon.ask.dispatcher.request.handler.HandlerInput;
import com.amazon.ask.dispatcher.request.handler.RequestHandler;
import com.amazon.ask.model.LaunchRequest;
import com.amazon.ask.model.Response;

import java.util.Optional;

import static com.amazon.ask.request.Predicates.requestType;

/**
 * Trata a abertura da skill ("Alexa, abrir minhas encomendas").
 * Mantém a sessão aberta, esperando uma pergunta.
 */
public class LaunchRequestHandler implements RequestHandler {

    @Override
    public boolean canHandle(HandlerInput input) {
        return input.matches(requestType(LaunchRequest.class));
    }

    @Override
    public Optional<Response> handle(HandlerInput input) {
        String speech = "Olá! Posso te contar sobre os seus pedidos pendentes. "
                + "Pergunte, por exemplo: quantos pedidos estão pendentes?";
        String reprompt = "Você pode perguntar: quantos pedidos estão pendentes?";

        return input.getResponseBuilder()
                .withSpeech(speech)
                .withReprompt(reprompt)
                .withShouldEndSession(false)
                .build();
    }
}
