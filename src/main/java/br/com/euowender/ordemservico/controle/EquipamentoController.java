package br.com.euowender.ordemservico.controle;

import br.com.euowender.ordemservico.dto.EquipamentoRequest;
import br.com.euowender.ordemservico.dto.EquipamentoResponse;
import br.com.euowender.ordemservico.servico.EquipamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/equipamentos")
@Tag(name = "Equipamentos", description = "Equipamentos vinculados aos clientes")
public class EquipamentoController {

    private final EquipamentoService equipamentoService;

    public EquipamentoController(EquipamentoService equipamentoService) {
        this.equipamentoService = equipamentoService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ATENDENTE')")
    @Operation(summary = "Cadastra um equipamento para um cliente (ADMIN, ATENDENTE)")
    public ResponseEntity<EquipamentoResponse> criar(@Valid @RequestBody EquipamentoRequest requisicao) {
        return ResponseEntity.status(HttpStatus.CREATED).body(equipamentoService.criar(requisicao));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um equipamento pelo id")
    public ResponseEntity<EquipamentoResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(equipamentoService.buscar(id));
    }

    @GetMapping("/cliente/{clienteId}")
    @Operation(summary = "Lista os equipamentos de um cliente")
    public ResponseEntity<List<EquipamentoResponse>> listarDoCliente(@PathVariable Long clienteId) {
        return ResponseEntity.ok(equipamentoService.listarDoCliente(clienteId));
    }
}
