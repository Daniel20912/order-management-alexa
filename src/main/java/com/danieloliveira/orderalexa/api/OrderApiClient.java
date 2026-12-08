package com.danieloliveira.orderalexa.api;

import com.danieloliveira.orderalexa.api.dto.OrderDto;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.logging.Logger;

/**
 * Cliente da API de pedidos. Usa o HttpClient do próprio JDK (sem dependências extras).
 * <p>
 * A URL base vem da variável de ambiente API_BASE_URL da função Lambda.
 * Os timeouts são curtos de propósito: a Alexa espera poucos segundos pela resposta da skill.
 */
public class OrderApiClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(4);
    private static final Logger LOG = Logger.getLogger(OrderApiClient.class.getName());

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OrderApiClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
        this.objectMapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    private static String baseUrl() {
        String url = System.getenv("API_BASE_URL");
        if (url == null || url.isBlank()) {
            throw new ApiException("A variável de ambiente API_BASE_URL não está configurada");
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    /**
     * Busca todos os pedidos com status PENDENTE, de qualquer data.
     * Endpoint: GET /order/status?status=PENDENTE
     */
    public List<OrderDto> findPending() {
        URI uri = URI.create(baseUrl() + "/order/status?status=PENDENTE");

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        try {
            long httpStart = System.nanoTime();
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            long httpMs = (System.nanoTime() - httpStart) / 1_000_000;

            if (response.statusCode() != 200) {
                throw new ApiException("A API respondeu com status HTTP " + response.statusCode());
            }

            long jsonStart = System.nanoTime();
            List<OrderDto> orders = objectMapper.readValue(response.body(), new TypeReference<List<OrderDto>>() {
            });
            long jsonMs = (System.nanoTime() - jsonStart) / 1_000_000;

            // Log temporário de diagnóstico de latência
            LOG.info("TEMPOS-API http=" + httpMs + "ms json=" + jsonMs + "ms pedidos=" + orders.size());
            return orders;
        } catch (IOException e) {
            throw new ApiException("Falha ao consultar a API de pedidos", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("A consulta à API foi interrompida", e);
        }
    }
}