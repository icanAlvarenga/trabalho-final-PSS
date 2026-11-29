package br.com.burgerexpress.pagamento.service;

import br.com.burgerexpress.shared.exception.ConflitoException;

/** O pedido já possui um pagamento aprovado (HTTP 409 pelo handler global, sem alterá-lo). */
public class PagamentoDuplicadoException extends ConflitoException {

    public PagamentoDuplicadoException(Long pedidoId) {
        super("O pedido " + pedidoId + " já possui um pagamento aprovado.");
    }
}
