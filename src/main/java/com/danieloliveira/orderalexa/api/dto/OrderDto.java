package com.danieloliveira.orderalexa.api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Pedido como devolvido pela API. Os nomes dos campos seguem exatamente o JSON da API.
 * O id é ignorado de propósito: a skill nunca precisa dele.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderDto {

    private ClientDto cliente;
    private String dataRetirada; // formato ISO: yyyy-MM-dd
    private String observacoes;
    private BigDecimal valorTotal;
    private List<OrderItemDto> itens = new ArrayList<>();

    public ClientDto getCliente() {
        return cliente;
    }

    public void setCliente(ClientDto cliente) {
        this.cliente = cliente;
    }

    public String getDataRetirada() {
        return dataRetirada;
    }

    public void setDataRetirada(String dataRetirada) {
        this.dataRetirada = dataRetirada;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    public void setValorTotal(BigDecimal valorTotal) {
        this.valorTotal = valorTotal;
    }

    public List<OrderItemDto> getItens() {
        return itens == null ? List.of() : itens;
    }

    public void setItens(List<OrderItemDto> itens) {
        this.itens = itens;
    }
}