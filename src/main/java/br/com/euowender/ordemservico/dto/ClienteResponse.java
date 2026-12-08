package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.Cliente;
import br.com.euowender.ordemservico.dominio.TipoCliente;

import java.time.LocalDateTime;

public record ClienteResponse(Long id, String nome, TipoCliente tipo, String documento,
                              String documentoFormatado, String email, String telefone,
                              String endereco, LocalDateTime criadoEm) {

    public static ClienteResponse de(Cliente c) {
        return new ClienteResponse(c.getId(), c.getNome(), c.getTipo(), c.getDocumento(),
                formatar(c.getDocumento()), c.getEmail(), c.getTelefone(), c.getEndereco(), c.getCriadoEm());
    }

    private static String formatar(String digitos) {
        if (digitos == null) {
            return null;
        }
        if (digitos.length() == 11) {
            return "%s.%s.%s-%s".formatted(digitos.substring(0, 3), digitos.substring(3, 6),
                    digitos.substring(6, 9), digitos.substring(9));
        }
        if (digitos.length() == 14) {
            return "%s.%s.%s/%s-%s".formatted(digitos.substring(0, 2), digitos.substring(2, 5),
                    digitos.substring(5, 8), digitos.substring(8, 12), digitos.substring(12));
        }
        return digitos;
    }
}
