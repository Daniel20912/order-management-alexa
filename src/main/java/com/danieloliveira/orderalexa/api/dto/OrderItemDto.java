package com.danieloliveira.orderalexa.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Item de um pedido (produto e quantidade).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderItemDto {

    private String nomeProduto;
    private Integer quantidade;

    public String getNomeProduto() {
        return nomeProduto;
    }

    public void setNomeProduto(String nomeProduto) {
        this.nomeProduto = nomeProduto;
    }

    public Integer getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(Integer quantidade) {
        this.quantidade = quantidade;
    }
}