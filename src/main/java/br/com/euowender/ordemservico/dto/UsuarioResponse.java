package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.Papel;
import br.com.euowender.ordemservico.dominio.Usuario;

import java.time.LocalDateTime;

public record UsuarioResponse(Long id, String nome, String email, Papel papel,
                              boolean ativo, LocalDateTime criadoEm) {

    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getPapel(),
                u.isAtivo(), u.getCriadoEm());
    }
}
