package br.com.euowender.ordemservico.excecao;

import br.com.euowender.ordemservico.dominio.StatusOrdem;

import java.util.stream.Collectors;

/** Transição não permitida pela máquina de estados → HTTP 409 com os próximos estados válidos. */
public class TransicaoInvalidaException extends ConflitoException {

    public TransicaoInvalidaException(StatusOrdem de, StatusOrdem para) {
        super("Transição inválida: ordem em %s não pode ir para %s. Próximos estados permitidos: %s"
                .formatted(de, para, de.proximosPermitidos().isEmpty()
                        ? "nenhum (estado final)"
                        : de.proximosPermitidos().stream().map(Enum::name).collect(Collectors.joining(", "))));
    }
}
