package br.com.euowender.ordemservico.servico;

import br.com.euowender.ordemservico.dominio.Equipamento;
import br.com.euowender.ordemservico.dto.EquipamentoRequest;
import br.com.euowender.ordemservico.dto.EquipamentoResponse;
import br.com.euowender.ordemservico.excecao.RecursoNaoEncontradoException;
import br.com.euowender.ordemservico.repositorio.EquipamentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EquipamentoService {

    private final EquipamentoRepository equipamentos;
    private final ClienteService clienteService;
    private final Clock relogio;

    public EquipamentoService(EquipamentoRepository equipamentos, ClienteService clienteService, Clock relogio) {
        this.equipamentos = equipamentos;
        this.clienteService = clienteService;
        this.relogio = relogio;
    }

    @Transactional
    public EquipamentoResponse criar(EquipamentoRequest requisicao) {
        var cliente = clienteService.buscarEntidade(requisicao.clienteId());
        var equipamento = new Equipamento(cliente, requisicao.tipo().trim(),
                vazioParaNulo(requisicao.marca()), vazioParaNulo(requisicao.modelo()),
                vazioParaNulo(requisicao.numeroSerie()), vazioParaNulo(requisicao.descricao()),
                LocalDateTime.now(relogio));
        return EquipamentoResponse.de(equipamentos.save(equipamento));
    }

    @Transactional(readOnly = true)
    public EquipamentoResponse buscar(Long id) {
        return EquipamentoResponse.de(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public List<EquipamentoResponse> listarDoCliente(Long clienteId) {
        clienteService.buscarEntidade(clienteId);
        return equipamentos.findByClienteIdOrderByIdDesc(clienteId).stream()
                .map(EquipamentoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public Equipamento buscarEntidade(Long id) {
        return equipamentos.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Equipamento", id));
    }

    private String vazioParaNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
