package br.com.euowender.ordemservico.seguranca;

import br.com.euowender.ordemservico.dominio.Papel;

import java.security.Principal;

/** Principal autenticado extraído do JWT (sem ir ao banco a cada requisição). */
public record UsuarioAutenticado(Long id, String email, String nome, Papel papel) implements Principal {

    @Override
    public String getName() {
        return email;
    }
}
