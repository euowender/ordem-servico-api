package br.com.euowender.ordemservico.dominio;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Máquina de estados da ordem de serviço.
 *
 * <pre>
 * ABERTA ──► EM_DIAGNOSTICO ──► AGUARDANDO_APROVACAO ──► EM_REPARO ──► PRONTA ──► ENTREGUE
 *   │              │                     │  ▲                  │
 *   └──────────────┴─────────────────────┴──┴──────────────────┴──► CANCELADA
 * </pre>
 *
 * Regras adicionais (guardas) vivem no serviço: ir para AGUARDANDO_APROVACAO exige
 * orçamento com itens; ir para EM_REPARO exige aprovação do cliente registrada.
 */
public enum StatusOrdem {
    ABERTA,
    EM_DIAGNOSTICO,
    AGUARDANDO_APROVACAO,
    EM_REPARO,
    PRONTA,
    ENTREGUE,
    CANCELADA;

    private static final Map<StatusOrdem, Set<StatusOrdem>> TRANSICOES = Map.of(
            ABERTA, EnumSet.of(EM_DIAGNOSTICO, CANCELADA),
            EM_DIAGNOSTICO, EnumSet.of(AGUARDANDO_APROVACAO, CANCELADA),
            AGUARDANDO_APROVACAO, EnumSet.of(EM_REPARO, EM_DIAGNOSTICO, CANCELADA),
            EM_REPARO, EnumSet.of(PRONTA, CANCELADA),
            PRONTA, EnumSet.of(ENTREGUE),
            ENTREGUE, EnumSet.noneOf(StatusOrdem.class),
            CANCELADA, EnumSet.noneOf(StatusOrdem.class));

    public boolean podeIrPara(StatusOrdem destino) {
        return TRANSICOES.get(this).contains(destino);
    }

    public Set<StatusOrdem> proximosPermitidos() {
        return TRANSICOES.get(this);
    }

    /** Estados em que o orçamento ainda pode ser editado (itens e peças). */
    public boolean orcamentoEditavel() {
        return this == ABERTA || this == EM_DIAGNOSTICO || this == AGUARDANDO_APROVACAO;
    }

    /** Estados que contam como ordem ativa para o limite simultâneo do técnico. */
    public boolean ativa() {
        return this == ABERTA || this == EM_DIAGNOSTICO || this == AGUARDANDO_APROVACAO || this == EM_REPARO;
    }

    public boolean terminal() {
        return this == ENTREGUE || this == CANCELADA;
    }
}
