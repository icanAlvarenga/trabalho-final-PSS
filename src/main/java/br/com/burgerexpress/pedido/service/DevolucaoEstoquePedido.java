package br.com.burgerexpress.pedido.service;

/** Contrato de catálogo consumido no cancelamento de pedidos. */
public interface DevolucaoEstoquePedido {

    /** Devolve ao estoque a quantidade reservada do produto, na mesma transação do cancelamento. */
    void devolverEstoque(Long produtoId, int quantidade);
}
