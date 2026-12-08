package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.Peca;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PecaResponse(Long id, String codigo, String nome, BigDecimal preco,
                           int estoque, LocalDateTime criadoEm) {

    public static PecaResponse de(Peca p) {
        return new PecaResponse(p.getId(), p.getCodigo(), p.getNome(), p.getPreco(),
                p.getEstoque(), p.getCriadoEm());
    }
}
