package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.shared.exception.ApiException;
import org.springframework.http.HttpStatus;

/** Transição de status não permitida para o estado atual do pedido (HTTP 409). */
public class TransicaoInvalidaException extends ApiException {

    public TransicaoInvalidaException(String detail) {
        super(HttpStatus.CONFLICT, "Transição de status inválida", detail);
    }
}
