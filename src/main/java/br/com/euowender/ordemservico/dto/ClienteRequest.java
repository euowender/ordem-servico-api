package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.TipoCliente;
import br.com.euowender.ordemservico.validacao.DocumentoValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank(message = "nome é obrigatório")
        @Size(max = 160, message = "nome deve ter no máximo 160 caracteres")
        String nome,

        @NotNull(message = "tipo é obrigatório (PF ou PJ)")
        TipoCliente tipo,

        @NotBlank(message = "documento é obrigatório")
        @DocumentoValido
        @Size(max = 18, message = "documento muito longo")
        String documento,

        @Email(message = "e-mail inválido")
        @Size(max = 160)
        String email,

        @Size(max = 30, message = "telefone deve ter no máximo 30 caracteres")
        String telefone,

        @Size(max = 255, message = "endereço deve ter no máximo 255 caracteres")
        String endereco) {
}
