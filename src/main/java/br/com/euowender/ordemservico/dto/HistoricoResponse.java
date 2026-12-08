package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.HistoricoTransicao;
import br.com.euowender.ordemservico.dominio.StatusOrdem;

import java.time.LocalDateTime;

public record HistoricoResponse(Long id, StatusOrdem de, StatusOrdem para, String usuarioNome,
                                String observacao, LocalDateTime criadoEm) {

    public static HistoricoResponse de(HistoricoTransicao h) {
        return new HistoricoResponse(h.getId(), h.getDeStatus(), h.getParaStatus(),
                h.getUsuario() == null ? null : h.getUsuario().getNome(),
                h.getObservacao(), h.getCriadoEm());
    }
}
