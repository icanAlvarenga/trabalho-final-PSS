package br.com.burgerexpress.entrega.exception;

import br.com.burgerexpress.shared.exception.ApiException;
import org.springframework.http.HttpStatus;

public class TransicaoEntregaInvalidaException extends ApiException {

    public TransicaoEntregaInvalidaException(String detail) {
        super(HttpStatus.CONFLICT, "Transição de entrega inválida", detail);
    }
}