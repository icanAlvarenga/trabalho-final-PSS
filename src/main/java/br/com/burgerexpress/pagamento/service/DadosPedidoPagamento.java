package br.com.burgerexpress.pagamento.service;

import br.com.burgerexpress.pedido.entity.StatusPedido;
import java.math.BigDecimal;

/** Só o que o módulo de pagamento precisa saber do pedido: identificação, status atual e total. */
public record DadosPedidoPagamento(Long id, StatusPedido status, BigDecimal total) {
}
