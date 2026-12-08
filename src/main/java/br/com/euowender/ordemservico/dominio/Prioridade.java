package br.com.euowender.ordemservico.dominio;

/** Prioridade da ordem, com o prazo de SLA em horas corridas a partir da abertura. */
public enum Prioridade {
    BAIXA(120),
    MEDIA(72),
    ALTA(24),
    CRITICA(8);

    private final int horasSla;

    Prioridade(int horasSla) {
        this.horasSla = horasSla;
    }

    public int horasSla() {
        return horasSla;
    }
}
