package br.com.euowender.ordemservico.dto;

import jakarta.validation.constraints.NotNull;

public record AtribuirTecnicoRequest(
        @NotNull(message = "tecnicoId é obrigatório")
        Long tecnicoId) {
}
