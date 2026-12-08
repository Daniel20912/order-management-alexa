package com.danieloliveira.orderalexa.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Cliente do pedido. Só o campo usado pela skill é mapeado; o restante do JSON é ignorado.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ClientDto {

    private String nome;

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }
}