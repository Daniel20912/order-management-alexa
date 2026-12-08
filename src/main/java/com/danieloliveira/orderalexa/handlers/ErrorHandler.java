package com.danieloliveira.orderalexa.handlers;

import com.amazon.ask.dispatcher.exception.ExceptionHandler;
import com.amazon.ask.dispatcher.request.handler.HandlerInput;
import com.amazon.ask.model.Response;

import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Captura qualquer exceção lançada pelos handlers (API fora do ar, timeout, JSON inválido...).
 * O erro real vai para o CloudWatch; para a usuária, uma mensagem simples e honesta,
 * sem nunca apresentar dados desatualizados como se fossem uma consulta bem-sucedida.
 */
public class ErrorHandler implements ExceptionHandler {

    private static final Logger LOG = Logger.getLogger(ErrorHandler.class.getName());

    @Override
    public boolean canHandle(HandlerInput input, Throwable throwable) {
        return true;
    }

    @Override
    public Optional<Response> handle(HandlerInput input, Throwable throwable) {
        LOG.log(Level.SEVERE, "Erro ao processar a requisição da skill", throwable);

        return input.getResponseBuilder()
                .withSpeech("Desculpe, não consegui consultar seus pedidos agora. Tente novamente em instantes.")
                .withShouldEndSession(true)
                .build();
    }
}