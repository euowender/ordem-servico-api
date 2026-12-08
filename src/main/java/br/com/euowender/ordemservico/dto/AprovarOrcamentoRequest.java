package br.com.euowender.ordemservico.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Registro da aprovação do orçamento pelo cliente (quem aprovou e por qual canal). */
public record AprovarOrcamentoRequest(
        @NotBlank(message = "informe quem aprovou (nome do cliente ou canal, ex.: 'Maria — WhatsApp')")
        @Size(max = 160)
        String aprovadoPor) {
}
