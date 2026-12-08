package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.Prioridade;
import br.com.euowender.ordemservico.dominio.StatusOrdem;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** DTOs dos relatórios agregados. */
public final class Relatorios {

    private Relatorios() {
    }

    public record PorStatus(StatusOrdem status, long total) {
    }

    public record TempoMedioReparo(long ordensConcluidas, double tempoMedioHoras,
                                   LocalDateTime inicio, LocalDateTime fim) {
    }

    public record Faturamento(BigDecimal total, long ordensEntregues,
                              LocalDateTime inicio, LocalDateTime fim) {
    }

    public record PecaMaisUsada(String codigo, String nome, long quantidadeTotal) {
    }

    public record SlaVencida(Long ordemId, String numero, String clienteNome, Prioridade prioridade,
                             StatusOrdem status, LocalDateTime prazoSla, long horasAtraso) {
    }
}
