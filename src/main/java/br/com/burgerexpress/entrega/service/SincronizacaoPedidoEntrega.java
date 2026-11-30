package br.com.burgerexpress.entrega.service;

public interface SincronizacaoPedidoEntrega {

    void marcarEmEntrega(Long pedidoId);
    void marcarEntregue(Long pedidoId);
}