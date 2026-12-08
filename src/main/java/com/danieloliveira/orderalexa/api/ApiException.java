package com.danieloliveira.orderalexa.api;

/**
 * Falha ao consultar a API de pedidos (rede, timeout, status HTTP inesperado, JSON inválido).
 * É capturada pelo ErrorHandler, que fala uma mensagem amigável para a usuária.
 */
public class ApiException extends RuntimeException {

    public ApiException(String message) {
        super(message);
    }

    public ApiException(String message, Throwable cause) {
        super(message, cause);
    }
}