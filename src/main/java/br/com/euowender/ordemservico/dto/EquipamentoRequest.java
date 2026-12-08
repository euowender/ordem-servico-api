package br.com.euowender.ordemservico.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EquipamentoRequest(
        @NotNull(message = "clienteId é obrigatório")
        Long clienteId,

        @NotBlank(message = "tipo é obrigatório")
        @Size(max = 60)
        String tipo,

        @Size(max = 80)
        String marca,

        @Size(max = 80)
        String modelo,

        @Size(max = 80)
        String numeroSerie,

        @Size(max = 500)
        String descricao) {
}
