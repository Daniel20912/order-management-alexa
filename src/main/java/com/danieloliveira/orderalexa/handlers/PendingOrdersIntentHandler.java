package com.danieloliveira.orderalexa.handlers;

import com.amazon.ask.dispatcher.request.handler.HandlerInput;
import com.amazon.ask.dispatcher.request.handler.RequestHandler;
import com.amazon.ask.model.Response;
import com.amazon.ask.response.ResponseBuilder;
import com.danieloliveira.orderalexa.api.OrderApiClient;
import com.danieloliveira.orderalexa.api.dto.OrderDto;
import com.danieloliveira.orderalexa.speech.PendingOrdersFormatter;
import com.danieloliveira.orderalexa.speech.PendingOrdersMessage;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import static com.amazon.ask.request.Predicates.intentName;

/**
 * Responde a "quantos pedidos estão pendentes?" consultando a API real.
 * Se a API falhar, a exceção sobe até o ErrorHandler, que fala uma mensagem amigável.
 */
public class PendingOrdersIntentHandler implements RequestHandler {

    // A Lambda roda em UTC; sem fixar o fuso, depois das 21h "hoje" seria o dia seguinte.
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final Logger LOG = Logger.getLogger(PendingOrdersIntentHandler.class.getName());

    private final OrderApiClient apiClient;
    private final PendingOrdersFormatter formatter;

    public PendingOrdersIntentHandler(OrderApiClient apiClient, PendingOrdersFormatter formatter) {
        this.apiClient = apiClient;
        this.formatter = formatter;
    }

    @Override
    public boolean canHandle(HandlerInput input) {
        return input.matches(intentName("PendingOrdersIntent"));
    }

    @Override
    public Optional<Response> handle(HandlerInput input) {
        long handlerStart = System.nanoTime();

        List<OrderDto> pending = apiClient.findPending();
        long apiMs = (System.nanoTime() - handlerStart) / 1_000_000;

        long formatStart = System.nanoTime();
        PendingOrdersMessage message = formatter.format(pending, LocalDate.now(ZONE));
        long formatMs = (System.nanoTime() - formatStart) / 1_000_000;

        ResponseBuilder response = input.getResponseBuilder()
                .withSpeech(message.speech())
                .withShouldEndSession(true);

        if (message.cardContent() != null) {
            response.withSimpleCard(message.cardTitle(), message.cardContent());
        }
        Optional<Response> built = response.build();

        // Log temporário de diagnóstico de latência
        long totalMs = (System.nanoTime() - handlerStart) / 1_000_000;
        LOG.info("TEMPOS-HANDLER api=" + apiMs + "ms formatacao=" + formatMs + "ms total=" + totalMs + "ms");
        return built;
    }
}