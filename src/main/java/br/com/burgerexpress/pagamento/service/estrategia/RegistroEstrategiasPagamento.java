package br.com.burgerexpress.pagamento.service.estrategia;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import br.com.burgerexpress.shared.exception.DadosInvalidosException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Seleciona a estratégia pelo método de pagamento. O Spring injeta todas as implementações de
 * PagamentoStrategy (DIP); uma nova estratégia entra aqui automaticamente, sem editar esta classe
 * nem o PagamentoService (OCP).
 */
@Component
public class RegistroEstrategiasPagamento {

    private final Map<MetodoPagamento, PagamentoStrategy> estrategias = new EnumMap<>(MetodoPagamento.class);

    public RegistroEstrategiasPagamento(List<PagamentoStrategy> disponiveis) {
        for (PagamentoStrategy estrategia : disponiveis) {
            PagamentoStrategy anterior = estrategias.put(estrategia.metodo(), estrategia);
            if (anterior != null) {
                throw new IllegalStateException(
                        "Mais de uma estratégia de pagamento para o método " + estrategia.metodo() + ".");
            }
        }
    }

    public PagamentoStrategy obter(MetodoPagamento metodo) {
        PagamentoStrategy estrategia = estrategias.get(metodo);
        if (estrategia == null) {
            throw new DadosInvalidosException("Método de pagamento não suportado: " + metodo + ".");
        }
        return estrategia;
    }
}
