package br.com.euowender.ordemservico.controle;

import br.com.euowender.ordemservico.dto.UsuarioRequest;
import br.com.euowender.ordemservico.dto.UsuarioResponse;
import br.com.euowender.ordemservico.servico.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuários", description = "Gestão de usuários e papéis (ADMIN)")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cria um usuário (ADMIN)")
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioRequest requisicao) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.criar(requisicao));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lista usuários (ADMIN)")
    public ResponseEntity<List<UsuarioResponse>> listar() {
        return ResponseEntity.ok(usuarioService.listar());
    }

    @GetMapping("/tecnicos")
    @Operation(summary = "Lista técnicos ativos (para atribuição de ordens)")
    public ResponseEntity<List<UsuarioResponse>> tecnicos() {
        return ResponseEntity.ok(usuarioService.listarTecnicosAtivos());
    }

    @PatchMapping("/{id}/ativo")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativa ou desativa um usuário (ADMIN)")
    public ResponseEntity<UsuarioResponse> alternarAtivo(@PathVariable Long id,
                                                         @RequestParam boolean ativo) {
        return ResponseEntity.ok(usuarioService.alternarAtivo(id, ativo));
    }
}
