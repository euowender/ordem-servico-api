package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.ItemOrcamento;
import br.com.euowender.ordemservico.dominio.TipoItem;

import java.math.BigDecimal;

public record ItemResponse(Long id, TipoItem tipo, String descricao, Long pecaId, String pecaCodigo,
                           int quantidade, BigDecimal precoUnitario, BigDecimal subtotal) {

    public static ItemResponse de(ItemOrcamento i) {
        return new ItemResponse(i.getId(), i.getTipo(), i.getDescricao(),
                i.getPeca() == null ? null : i.getPeca().getId(),
                i.getPeca() == null ? null : i.getPeca().getCodigo(),
                i.getQuantidade(), i.getPrecoUnitario(), i.getSubtotal());
    }
}
