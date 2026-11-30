package br.com.burgerexpress.pagamento.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Registro de um pagamento SIMULADO. Não guarda número de cartão, CVV, senha nem dado bancário:
 * apenas o método (rótulo), o resultado simulado e uma referência fictícia.
 */
@Entity
@Table(name = "pagamentos", indexes = @Index(name = "idx_pagamentos_pedido", columnList = "pedido_id"))
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pedido_id", nullable = false, updatable = false)
    private Long pedidoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private MetodoPagamento metodo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private StatusPagamento status;

    @Column(nullable = false, updatable = false, precision = 30, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false, updatable = false)
    private Instant dataCriacao;

    @Column(nullable = false, updatable = false, length = 60)
    private String referenciaSimulada;

    protected Pagamento() {
    }

    public Pagamento(Long pedidoId, MetodoPagamento metodo, StatusPagamento status, BigDecimal valor,
                     String referenciaSimulada) {
        this.pedidoId = pedidoId;
        this.metodo = metodo;
        this.status = status;
        this.valor = valor;
        this.referenciaSimulada = referenciaSimulada;
        this.dataCriacao = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getPedidoId() {
        return pedidoId;
    }

    public MetodoPagamento getMetodo() {
        return metodo;
    }

    public StatusPagamento getStatus() {
        return status;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public Instant getDataCriacao() {
        return dataCriacao;
    }

    public String getReferenciaSimulada() {
        return referenciaSimulada;
    }
}
