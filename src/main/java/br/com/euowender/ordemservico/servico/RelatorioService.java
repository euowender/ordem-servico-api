package br.com.euowender.ordemservico.servico;

import br.com.euowender.ordemservico.dominio.StatusOrdem;
import br.com.euowender.ordemservico.dominio.TipoItem;
import br.com.euowender.ordemservico.dto.Relatorios;
import br.com.euowender.ordemservico.excecao.RequisicaoInvalidaException;
import br.com.euowender.ordemservico.repositorio.OrdemServicoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class RelatorioService {

    private final OrdemServicoRepository ordens;
    private final Clock relogio;

    public RelatorioService(OrdemServicoRepository ordens, Clock relogio) {
        this.ordens = ordens;
        this.relogio = relogio;
    }

    /** Contagem por status, incluindo status com zero ordens. */
    @Transactional(readOnly = true)
    public List<Relatorios.PorStatus> ordensPorStatus() {
        Map<StatusOrdem, Long> contagem = new EnumMap<>(StatusOrdem.class);
        for (StatusOrdem status : StatusOrdem.values()) {
            contagem.put(status, 0L);
        }
        ordens.contarPorStatus().forEach(linha ->
                contagem.put((StatusOrdem) linha[0], ((Number) linha[1]).longValue()));
        return contagem.entrySet().stream()
                .map(e -> new Relatorios.PorStatus(e.getKey(), e.getValue()))
                .toList();
    }

    /** Tempo médio entre abertura e conclusão (PRONTA) das ordens concluídas no período. */
    @Transactional(readOnly = true)
    public Relatorios.TempoMedioReparo tempoMedioReparo(LocalDateTime inicio, LocalDateTime fim) {
        validarPeriodo(inicio, fim);
        var concluidas = ordens.concluidasNoPeriodo(inicio, fim);
        double mediaHoras = concluidas.stream()
                .mapToLong(o -> Duration.between(o.getAbertaEm(), o.getConcluidaEm()).toMinutes())
                .average()
                .orElse(0.0) / 60.0;
        double mediaArredondada = BigDecimal.valueOf(mediaHoras)
                .setScale(2, RoundingMode.HALF_UP).doubleValue();
        return new Relatorios.TempoMedioReparo(concluidas.size(), mediaArredondada, inicio, fim);
    }

    /** Faturamento: soma dos orçamentos das ordens ENTREGUES no período. */
    @Transactional(readOnly = true)
    public Relatorios.Faturamento faturamento(LocalDateTime inicio, LocalDateTime fim) {
        validarPeriodo(inicio, fim);
        var linhas = ordens.faturamentoNoPeriodo(inicio, fim, StatusOrdem.ENTREGUE);
        BigDecimal total = BigDecimal.ZERO;
        long entregues = 0;
        if (!linhas.isEmpty()) {
            Object[] linha = linhas.get(0);
            total = linha[0] == null ? BigDecimal.ZERO
                    : new BigDecimal(linha[0].toString()).setScale(2, RoundingMode.HALF_UP);
            entregues = linha[1] == null ? 0 : ((Number) linha[1]).longValue();
        }
        return new Relatorios.Faturamento(total, entregues, inicio, fim);
    }

    @Transactional(readOnly = true)
    public List<Relatorios.PecaMaisUsada> pecasMaisUsadas(int limite) {
        int limiteSeguro = Math.max(1, Math.min(limite, 50));
        return ordens.pecasMaisUsadas(TipoItem.PECA, PageRequest.of(0, limiteSeguro)).stream()
                .map(linha -> new Relatorios.PecaMaisUsada(
                        (String) linha[0], (String) linha[1], ((Number) linha[2]).longValue()))
                .toList();
    }

    /** Ordens com SLA vencido (ainda não prontas/entregues/canceladas), da mais atrasada à menos. */
    @Transactional(readOnly = true)
    public List<Relatorios.SlaVencida> slaVencidas() {
        LocalDateTime agora = LocalDateTime.now(relogio);
        return ordens.listarVencidas(agora, OrdemServicoService.STATUS_NAO_VENCEM).stream()
                .map(o -> new Relatorios.SlaVencida(o.getId(), o.getNumero(), o.getCliente().getNome(),
                        o.getPrioridade(), o.getStatus(), o.getPrazoSla(),
                        Math.max(0, Duration.between(o.getPrazoSla(), agora).toHours())))
                .toList();
    }

    private void validarPeriodo(LocalDateTime inicio, LocalDateTime fim) {
        if (inicio == null || fim == null) {
            throw new RequisicaoInvalidaException("Informe inicio e fim do período");
        }
        if (!fim.isAfter(inicio)) {
            throw new RequisicaoInvalidaException("O fim do período deve ser posterior ao início");
        }
    }
}
