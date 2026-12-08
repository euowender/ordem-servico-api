package br.com.euowender.ordemservico.controle;

import br.com.euowender.ordemservico.dto.PaginaDTO;
import br.com.euowender.ordemservico.dto.PecaRequest;
import br.com.euowender.ordemservico.dto.PecaResponse;
import br.com.euowender.ordemservico.servico.PecaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pecas")
@Tag(name = "Peças", description = "Catálogo e estoque de peças")
public class PecaController {

    private final PecaService pecaService;

    public PecaController(PecaService pecaService) {
        this.pecaService = pecaService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cadastra uma peça (ADMIN)")
    public ResponseEntity<PecaResponse> criar(@Valid @RequestBody PecaRequest requisicao) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pecaService.criar(requisicao));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualiza nome, preço e estoque da peça (ADMIN)")
    public ResponseEntity<PecaResponse> atualizar(@PathVariable Long id,
                                                  @Valid @RequestBody PecaRequest requisicao) {
        return ResponseEntity.ok(pecaService.atualizar(id, requisicao));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma peça pelo id")
    public ResponseEntity<PecaResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(pecaService.buscar(id));
    }

    @GetMapping
    @Operation(summary = "Lista peças com busca por nome/código e filtro de estoque")
    public ResponseEntity<PaginaDTO<PecaResponse>> listar(
            @RequestParam(required = false) String termo,
            @RequestParam(defaultValue = "false") boolean somenteComEstoque,
            @PageableDefault(size = 20, sort = "nome", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(pecaService.listar(termo, somenteComEstoque, pageable));
    }
}
