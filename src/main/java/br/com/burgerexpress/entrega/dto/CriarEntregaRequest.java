package br.com.burgerexpress.entrega.dto;

import jakarta.validation.constraints.Size;

public record CriarEntregaRequest(
        @Size(max = 120, message = "nomeEntregador deve ter no máximo 120 caracteres.")
        String nomeEntregador,
        @Size(max = 255, message = "observacoes deve ter no máximo 255 caracteres.")
        String observacoes
) {
}