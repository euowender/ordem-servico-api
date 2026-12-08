package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.Equipamento;

import java.time.LocalDateTime;

public record EquipamentoResponse(Long id, Long clienteId, String clienteNome, String tipo,
                                  String marca, String modelo, String numeroSerie,
                                  String descricao, LocalDateTime criadoEm) {

    public static EquipamentoResponse de(Equipamento e) {
        return new EquipamentoResponse(e.getId(), e.getCliente().getId(), e.getCliente().getNome(),
                e.getTipo(), e.getMarca(), e.getModelo(), e.getNumeroSerie(), e.getDescricao(), e.getCriadoEm());
    }
}
