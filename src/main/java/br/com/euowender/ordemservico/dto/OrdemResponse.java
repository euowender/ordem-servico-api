package br.com.euowender.ordemservico.dto;

import br.com.euowender.ordemservico.dominio.OrdemServico;
import br.com.euowender.ordemservico.dominio.Prioridade;
import br.com.euowender.ordemservico.dominio.StatusOrdem;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrdemResponse(
        Long id,
        String numero,
        Long clienteId,
        String clienteNome,
        Long equipamentoId,
        String equipamentoResumo,
        Long tecnicoId,
        String tecnicoNome,
        Prioridade prioridade,
        StatusOrdem status,
        String descricaoProblema,
        String diagnostico,
        boolean orcamentoAprovado,
        LocalDateTime aprovadoEm,
        String aprovadoPor,
        LocalDateTime abertaEm,
        LocalDateTime prazoSla,
        boolean slaVencido,
        LocalDateTime concluidaEm,
        LocalDateTime entregueEm,
        LocalDateTime canceladaEm,
        BigDecimal totalOrcamento,
        List<ItemResponse> itens,
        List<HistoricoResponse> historico) {

    public static OrdemResponse de(OrdemServico o, BigDecimal total,
                                   List<ItemResponse> itens, List<HistoricoResponse> historico,
                                   LocalDateTime agora) {
        String equipamentoResumo = "%s %s %s".formatted(
                nullParaVazio(o.getEquipamento().getTipo()),
                nullParaVazio(o.getEquipamento().getMarca()),
                nullParaVazio(o.getEquipamento().getModelo())).trim().replaceAll("\\s+", " ");
        return new OrdemResponse(
                o.getId(), o.getNumero(),
                o.getCliente().getId(), o.getCliente().getNome(),
                o.getEquipamento().getId(), equipamentoResumo,
                o.getTecnico() == null ? null : o.getTecnico().getId(),
                o.getTecnico() == null ? null : o.getTecnico().getNome(),
                o.getPrioridade(), o.getStatus(), o.getDescricaoProblema(), o.getDiagnostico(),
                o.isOrcamentoAprovado(), o.getAprovadoEm(), o.getAprovadoPor(),
                o.getAbertaEm(), o.getPrazoSla(), o.slaVencido(agora),
                o.getConcluidaEm(), o.getEntregueEm(), o.getCanceladaEm(),
                total, itens, historico);
    }

    private static String nullParaVazio(String valor) {
        return valor == null ? "" : valor;
    }
}
