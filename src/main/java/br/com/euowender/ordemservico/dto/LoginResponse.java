package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.Papel;

import java.time.LocalDateTime;

public record LoginResponse(String token, String tipo, LocalDateTime expiraEm, UsuarioResumo usuario) {

    public record UsuarioResumo(Long id, String nome, String email, Papel papel) {
    }
}
