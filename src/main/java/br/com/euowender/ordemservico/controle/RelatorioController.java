package br.com.euowender.ordemservico.controle;

import br.com.euowender.ordemservico.dto.Relatorios;
import br.com.euowender.ordemservico.servico.RelatorioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/relatorios")
@Tag(name = "Relatórios", description = "Indicadores operacionais e financeiros")
public class RelatorioController {

    private final RelatorioService relatorioService;

    public RelatorioController(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    @GetMapping("/ordens-por-status")
    @Operation(summary = "Quantidade de ordens em cada status")
    public ResponseEntity<List<Relatorios.PorStatus>> ordensPorStatus() {
        return ResponseEntity.ok(relatorioService.ordensPorStatus());
    }

    @GetMapping("/tempo-medio-reparo")
    @Operation(summary = "Tempo médio (horas) entre abertura e conclusão no período")
    public ResponseEntity<Relatorios.TempoMedioReparo> tempoMedioReparo(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim) {
        return ResponseEntity.ok(relatorioService.tempoMedioReparo(inicio, fim));
    }

    @GetMapping("/faturamento")
    @Operation(summary = "Faturamento das ordens entregues no período")
    public ResponseEntity<Relatorios.Faturamento> faturamento(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim) {
        return ResponseEntity.ok(relatorioService.faturamento(inicio, fim));
    }

    @GetMapping("/pecas-mais-usadas")
    @Operation(summary = "Peças mais utilizadas nos orçamentos")
    public ResponseEntity<List<Relatorios.PecaMaisUsada>> pecasMaisUsadas(
            @RequestParam(defaultValue = "5") int limite) {
        return ResponseEntity.ok(relatorioService.pecasMaisUsadas(limite));
    }

    @GetMapping("/sla-vencidas")
    @Operation(summary = "Ordens com SLA vencido, da mais atrasada à menos")
    public ResponseEntity<List<Relatorios.SlaVencida>> slaVencidas() {
        return ResponseEntity.ok(relatorioService.slaVencidas());
    }
}
