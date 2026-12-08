package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.StatusOrdem;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransicaoRequest(
        @NotNull(message = "estado de destino (para) é obrigatório")
        StatusOrdem para,

        @Size(max = 500, message = "observação deve ter no máximo 500 caracteres")
        String observacao,

        @Size(max = 2000, message = "diagnóstico deve ter no máximo 2000 caracteres")
        String diagnostico) {
}
