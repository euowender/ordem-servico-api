package br.com.euowender.ordemservico.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PecaRequest(
        @NotBlank(message = "código é obrigatório")
        @Size(max = 40)
        String codigo,

        @NotBlank(message = "nome é obrigatório")
        @Size(max = 160)
        String nome,

        @NotNull(message = "preço é obrigatório")
        @DecimalMin(value = "0.00", message = "preço não pode ser negativo")
        BigDecimal preco,

        @NotNull(message = "estoque é obrigatório")
        @Min(value = 0, message = "estoque não pode ser negativo")
        Integer estoque) {
}
