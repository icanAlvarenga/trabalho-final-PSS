package br.com.burgerexpress.entrega.dto;

import br.com.burgerexpress.entrega.entity.StatusEntrega;
import jakarta.validation.constraints.NotNull;

public record AtualizarStatusEntregaRequest(
        @NotNull(message = "status é obrigatório.")
        StatusEntrega status
) {
}
