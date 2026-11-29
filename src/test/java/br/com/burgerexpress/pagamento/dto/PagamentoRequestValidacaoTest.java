package br.com.burgerexpress.pagamento.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PagamentoRequestValidacaoTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void iniciar() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void encerrar() {
        fabrica.close();
    }

    @Test
    void requestCompletoEhValido() {
        PagamentoRequest request = new PagamentoRequest(MetodoPagamento.PIX, ResultadoSimulado.APROVADO);

        Set<ConstraintViolation<PagamentoRequest>> violacoes = validador.validate(request);

        assertTrue(violacoes.isEmpty());
    }

    @Test
    void metodoEhObrigatorio() {
        PagamentoRequest request = new PagamentoRequest(null, ResultadoSimulado.APROVADO);

        Set<ConstraintViolation<PagamentoRequest>> violacoes = validador.validate(request);

        assertEquals(1, violacoes.size());
        assertEquals("metodo", violacoes.iterator().next().getPropertyPath().toString());
    }

    @Test
    void resultadoSimuladoEhObrigatorio() {
        PagamentoRequest request = new PagamentoRequest(MetodoPagamento.CARTAO, null);

        Set<ConstraintViolation<PagamentoRequest>> violacoes = validador.validate(request);

        assertEquals(1, violacoes.size());
        assertEquals("resultadoSimulado", violacoes.iterator().next().getPropertyPath().toString());
    }

    @Test
    void semNenhumCampoHaDuasViolacoes() {
        PagamentoRequest request = new PagamentoRequest(null, null);

        Set<ConstraintViolation<PagamentoRequest>> violacoes = validador.validate(request);

        assertEquals(2, violacoes.size());
    }
}
