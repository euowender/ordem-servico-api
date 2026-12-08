package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.Prioridade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OrdemRequest(
        @NotNull(message = "clienteId é obrigatório")
        Long clienteId,

        @NotNull(message = "equipamentoId é obrigatório")
        Long equipamentoId,

        Long tecnicoId,

        @NotNull(message = "prioridade é obrigatória")
        Prioridade prioridade,

        @NotBlank(message = "descrição do problema é obrigatória")
        @Size(max = 1000, message = "descrição deve ter no máximo 1000 caracteres")
        String descricaoProblema) {
}
