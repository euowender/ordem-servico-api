package br.com.euowender.ordemservico.dominio;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class StatusOrdemTest {

    @ParameterizedTest(name = "transição válida: {0} -> {1}")
    @CsvSource({
            "ABERTA, EM_DIAGNOSTICO",
            "ABERTA, CANCELADA",
            "EM_DIAGNOSTICO, AGUARDANDO_APROVACAO",
            "EM_DIAGNOSTICO, CANCELADA",
            "AGUARDANDO_APROVACAO, EM_REPARO",
            "AGUARDANDO_APROVACAO, EM_DIAGNOSTICO",
            "AGUARDANDO_APROVACAO, CANCELADA",
            "EM_REPARO, PRONTA",
            "EM_REPARO, CANCELADA",
            "PRONTA, ENTREGUE"
    })
    void transicoesValidas(StatusOrdem de, StatusOrdem para) {
        assertThat(de.podeIrPara(para)).isTrue();
    }

    @ParameterizedTest(name = "transição inválida: {0} -> {1}")
    @CsvSource({
            "ABERTA, AGUARDANDO_APROVACAO",
            "ABERTA, EM_REPARO",
            "ABERTA, PRONTA",
            "ABERTA, ENTREGUE",
            "ABERTA, ABERTA",
            "EM_DIAGNOSTICO, EM_REPARO",
            "EM_DIAGNOSTICO, PRONTA",
            "EM_DIAGNOSTICO, ENTREGUE",
            "EM_DIAGNOSTICO, ABERTA",
            "AGUARDANDO_APROVACAO, PRONTA",
            "AGUARDANDO_APROVACAO, ENTREGUE",
            "AGUARDANDO_APROVACAO, ABERTA",
            "EM_REPARO, AGUARDANDO_APROVACAO",
            "EM_REPARO, ENTREGUE",
            "EM_REPARO, EM_DIAGNOSTICO",
            "PRONTA, EM_REPARO",
            "PRONTA, CANCELADA",
            "PRONTA, ABERTA"
    })
    void transicoesInvalidas(StatusOrdem de, StatusOrdem para) {
        assertThat(de.podeIrPara(para)).isFalse();
    }

    @ParameterizedTest(name = "estado final {0} não transiciona")
    @EnumSource(value = StatusOrdem.class, names = {"ENTREGUE", "CANCELADA"})
    void estadosFinaisNaoTransicionam(StatusOrdem terminal) {
        assertThat(terminal.terminal()).isTrue();
        assertThat(terminal.proximosPermitidos()).isEmpty();
        for (StatusOrdem destino : StatusOrdem.values()) {
            assertThat(terminal.podeIrPara(destino)).isFalse();
        }
    }

    @Test
    void orcamentoEditavelApenasAntesDoReparo() {
        assertThat(StatusOrdem.ABERTA.orcamentoEditavel()).isTrue();
        assertThat(StatusOrdem.EM_DIAGNOSTICO.orcamentoEditavel()).isTrue();
        assertThat(StatusOrdem.AGUARDANDO_APROVACAO.orcamentoEditavel()).isTrue();
        assertThat(StatusOrdem.EM_REPARO.orcamentoEditavel()).isFalse();
        assertThat(StatusOrdem.PRONTA.orcamentoEditavel()).isFalse();
        assertThat(StatusOrdem.ENTREGUE.orcamentoEditavel()).isFalse();
        assertThat(StatusOrdem.CANCELADA.orcamentoEditavel()).isFalse();
    }

    @Test
    void estadosAtivosParaLimiteDoTecnico() {
        assertThat(StatusOrdem.ABERTA.ativa()).isTrue();
        assertThat(StatusOrdem.EM_DIAGNOSTICO.ativa()).isTrue();
        assertThat(StatusOrdem.AGUARDANDO_APROVACAO.ativa()).isTrue();
        assertThat(StatusOrdem.EM_REPARO.ativa()).isTrue();
        assertThat(StatusOrdem.PRONTA.ativa()).isFalse();
        assertThat(StatusOrdem.ENTREGUE.ativa()).isFalse();
        assertThat(StatusOrdem.CANCELADA.ativa()).isFalse();
    }

    @Test
    void slaPorPrioridade() {
        assertThat(Prioridade.CRITICA.horasSla()).isEqualTo(8);
        assertThat(Prioridade.ALTA.horasSla()).isEqualTo(24);
        assertThat(Prioridade.MEDIA.horasSla()).isEqualTo(72);
        assertThat(Prioridade.BAIXA.horasSla()).isEqualTo(120);
    }
}
