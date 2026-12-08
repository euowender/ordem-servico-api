package br.com.euowender.ordemservico.excecao;

/** Requisição semanticamente inválida (combinação de campos) → HTTP 400. */
public class RequisicaoInvalidaException extends RuntimeException {

    public RequisicaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
