package br.com.euowender.ordemservico.excecao;

/** Violação de regra de negócio ou de estado → HTTP 409. */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
