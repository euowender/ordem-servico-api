package br.com.euowender.ordemservico.controle;

import br.com.euowender.ordemservico.dominio.Prioridade;
import br.com.euowender.ordemservico.dominio.StatusOrdem;
import br.com.euowender.ordemservico.dto.AprovarOrcamentoRequest;
import br.com.euowender.ordemservico.dto.AtribuirTecnicoRequest;
import br.com.euowender.ordemservico.dto.ItemRequest;
import br.com.euowender.ordemservico.dto.OrdemRequest;
import br.com.euowender.ordemservico.dto.OrdemResponse;
import br.com.euowender.ordemservico.dto.PaginaDTO;
import br.com.euowender.ordemservico.dto.TransicaoRequest;
import br.com.euowender.ordemservico.seguranca.UsuarioAutenticado;
import br.com.euowender.ordemservico.servico.OrdemServicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ordens")
@Tag(name = "Ordens de serviço", description = "Abertura, orçamento, máquina de estados e histórico")
public class OrdemController {

    private final OrdemServicoService ordemService;

    public OrdemController(OrdemServicoService ordemService) {
        this.ordemService = ordemService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ATENDENTE')")
    @Operation(summary = "Abre uma ordem de serviço (ADMIN, ATENDENTE)")
    public ResponseEntity<OrdemResponse> criar(@Valid @RequestBody OrdemRequest requisicao,
                                               @AuthenticationPrincipal UsuarioAutenticado autor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ordemService.criar(requisicao, autor));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhe da ordem: itens, total e histórico de transições")
    public ResponseEntity<OrdemResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(ordemService.buscar(id));
    }

    @GetMapping
    @Operation(summary = "Lista ordens com filtros (status, prioridade, cliente, técnico, vencidas)")
    public ResponseEntity<PaginaDTO<OrdemResponse>> listar(
            @RequestParam(required = false) StatusOrdem status,
            @RequestParam(required = false) Prioridade prioridade,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long tecnicoId,
            @RequestParam(defaultValue = "false") boolean vencidas,
            @PageableDefault(size = 20, sort = "abertaEm", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ordemService.listar(status, prioridade, clienteId, tecnicoId, vencidas, pageable));
    }

    @PostMapping("/{id}/transicoes")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Executa uma transição da máquina de estados (ADMIN, TECNICO)")
    public ResponseEntity<OrdemResponse> transicionar(@PathVariable Long id,
                                                      @Valid @RequestBody TransicaoRequest requisicao,
                                                      @AuthenticationPrincipal UsuarioAutenticado autor) {
        return ResponseEntity.ok(ordemService.transicionar(id, requisicao, autor));
    }

    @PostMapping("/{id}/aprovar-orcamento")
    @PreAuthorize("hasAnyRole('ADMIN', 'ATENDENTE')")
    @Operation(summary = "Registra a aprovação do orçamento pelo cliente (ADMIN, ATENDENTE)")
    public ResponseEntity<OrdemResponse> aprovarOrcamento(@PathVariable Long id,
                                                          @Valid @RequestBody AprovarOrcamentoRequest requisicao,
                                                          @AuthenticationPrincipal UsuarioAutenticado autor) {
        return ResponseEntity.ok(ordemService.aprovarOrcamento(id, requisicao, autor));
    }

    @PutMapping("/{id}/tecnico")
    @PreAuthorize("hasAnyRole('ADMIN', 'ATENDENTE')")
    @Operation(summary = "Atribui o técnico responsável, respeitando o limite de ordens ativas")
    public ResponseEntity<OrdemResponse> atribuirTecnico(@PathVariable Long id,
                                                         @Valid @RequestBody AtribuirTecnicoRequest requisicao,
                                                         @AuthenticationPrincipal UsuarioAutenticado autor) {
        return ResponseEntity.ok(ordemService.atribuirTecnico(id, requisicao.tecnicoId(), autor));
    }

    @PostMapping("/{id}/itens")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Adiciona item ao orçamento; peças baixam o estoque (ADMIN, TECNICO)")
    public ResponseEntity<OrdemResponse> adicionarItem(@PathVariable Long id,
                                                       @Valid @RequestBody ItemRequest requisicao) {
        return ResponseEntity.ok(ordemService.adicionarItem(id, requisicao));
    }

    @DeleteMapping("/{id}/itens/{itemId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECNICO')")
    @Operation(summary = "Remove item do orçamento e devolve o estoque da peça (ADMIN, TECNICO)")
    public ResponseEntity<OrdemResponse> removerItem(@PathVariable Long id, @PathVariable Long itemId) {
        return ResponseEntity.ok(ordemService.removerItem(id, itemId));
    }
}
