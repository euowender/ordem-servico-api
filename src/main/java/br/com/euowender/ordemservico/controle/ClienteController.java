package br.com.euowender.ordemservico.controle;

import br.com.euowender.ordemservico.dto.ClienteRequest;
import br.com.euowender.ordemservico.dto.ClienteResponse;
import br.com.euowender.ordemservico.dto.PaginaDTO;
import br.com.euowender.ordemservico.servico.ClienteService;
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
@RequestMapping("/api/clientes")
@Tag(name = "Clientes", description = "Cadastro de clientes PF/PJ com validação de CPF/CNPJ")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ATENDENTE')")
    @Operation(summary = "Cadastra um cliente (ADMIN, ATENDENTE)")
    public ResponseEntity<ClienteResponse> criar(@Valid @RequestBody ClienteRequest requisicao) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.criar(requisicao));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ATENDENTE')")
    @Operation(summary = "Atualiza dados de contato do cliente (documento não muda)")
    public ResponseEntity<ClienteResponse> atualizar(@PathVariable Long id,
                                                     @Valid @RequestBody ClienteRequest requisicao) {
        return ResponseEntity.ok(clienteService.atualizar(id, requisicao));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um cliente pelo id")
    public ResponseEntity<ClienteResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.buscar(id));
    }

    @GetMapping
    @Operation(summary = "Lista clientes com filtros por nome/documento e paginação")
    public ResponseEntity<PaginaDTO<ClienteResponse>> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String documento,
            @PageableDefault(size = 20, sort = "nome", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(clienteService.listar(nome, documento, pageable));
    }
}
