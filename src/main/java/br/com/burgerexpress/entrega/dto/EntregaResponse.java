package br.com.burgerexpress.entrega.dto;

import br.com.burgerexpress.entrega.entity.StatusEntrega;
import java.time.LocalDateTime;

public record EntregaResponse(
        Long id,
        Long pedidoId,
        StatusEntrega status,
        String nomeEntregador,
        String observacoes,
        LocalDateTime dataCriacao,
        LocalDateTime dataSaida,
        LocalDateTime dataEntrega
) {
}
