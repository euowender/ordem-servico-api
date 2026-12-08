package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.TipoItem;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Para itens do tipo PECA, informe pecaId: o preço unitário vem do cadastro da peça
 * e o estoque é baixado na inclusão. Para SERVICO, informe descricao e precoUnitario.
 */
public record ItemRequest(
        @NotNull(message = "tipo é obrigatório (SERVICO ou PECA)")
        TipoItem tipo,

        @Size(max = 255)
        String descricao,

        Long pecaId,

        @NotNull(message = "quantidade é obrigatória")
        @Min(value = 1, message = "quantidade deve ser pelo menos 1")
        Integer quantidade,

        @DecimalMin(value = "0.00", message = "preço unitário não pode ser negativo")
        BigDecimal precoUnitario) {
}
