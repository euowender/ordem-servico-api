package br.com.euowender.ordemservico.servico;

import br.com.euowender.ordemservico.dominio.HistoricoTransicao;
import br.com.euowender.ordemservico.dominio.ItemOrcamento;
import br.com.euowender.ordemservico.dominio.OrdemServico;
import br.com.euowender.ordemservico.dominio.Papel;
import br.com.euowender.ordemservico.dominio.Prioridade;
import br.com.euowender.ordemservico.dominio.StatusOrdem;
import br.com.euowender.ordemservico.dominio.TipoItem;
import br.com.euowender.ordemservico.dominio.Usuario;
import br.com.euowender.ordemservico.dto.AprovarOrcamentoRequest;
import br.com.euowender.ordemservico.dto.HistoricoResponse;
import br.com.euowender.ordemservico.dto.ItemRequest;
import br.com.euowender.ordemservico.dto.ItemResponse;
import br.com.euowender.ordemservico.dto.OrdemRequest;
import br.com.euowender.ordemservico.dto.OrdemResponse;
import br.com.euowender.ordemservico.dto.PaginaDTO;
import br.com.euowender.ordemservico.dto.TransicaoRequest;
import br.com.euowender.ordemservico.excecao.ConflitoException;
import br.com.euowender.ordemservico.excecao.RecursoNaoEncontradoException;
import br.com.euowender.ordemservico.excecao.RequisicaoInvalidaException;
import br.com.euowender.ordemservico.excecao.TransicaoInvalidaException;
import br.com.euowender.ordemservico.repositorio.HistoricoTransicaoRepository;
import br.com.euowender.ordemservico.repositorio.ItemOrcamentoRepository;
import br.com.euowender.ordemservico.repositorio.OrdemServicoRepository;
import br.com.euowender.ordemservico.repositorio.UsuarioRepository;
import br.com.euowender.ordemservico.seguranca.UsuarioAutenticado;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Regras centrais da ordem de serviço: abertura com SLA, máquina de estados com
 * guardas, orçamento com baixa/estorno de estoque, aprovação do cliente,
 * atribuição de técnico com limite simultâneo e histórico auditável.
 */
@Service
public class OrdemServicoService {

    /** Estados que não contam como SLA vencido (pronta aguarda retirada, não reparo). */
    public static final List<StatusOrdem> STATUS_NAO_VENCEM =
            List.of(StatusOrdem.ENTREGUE, StatusOrdem.CANCELADA, StatusOrdem.PRONTA);

    private static final List<StatusOrdem> STATUS_ATIVOS =
            List.of(StatusOrdem.ABERTA, StatusOrdem.EM_DIAGNOSTICO,
                    StatusOrdem.AGUARDANDO_APROVACAO, StatusOrdem.EM_REPARO);

    private final OrdemServicoRepository ordens;
    private final ItemOrcamentoRepository itens;
    private final HistoricoTransicaoRepository historico;
    private final UsuarioRepository usuarios;
    private final ClienteService clienteService;
    private final EquipamentoService equipamentoService;
    private final PecaService pecaService;
    private final Clock relogio;
    private final int limiteOrdensTecnico;

    public OrdemServicoService(OrdemServicoRepository ordens,
                               ItemOrcamentoRepository itens,
                               HistoricoTransicaoRepository historico,
                               UsuarioRepository usuarios,
                               ClienteService clienteService,
                               EquipamentoService equipamentoService,
                               PecaService pecaService,
                               Clock relogio,
                               @Value("${app.tecnico.limite-ordens-ativas:5}") int limiteOrdensTecnico) {
        this.ordens = ordens;
        this.itens = itens;
        this.historico = historico;
        this.usuarios = usuarios;
        this.clienteService = clienteService;
        this.equipamentoService = equipamentoService;
        this.pecaService = pecaService;
        this.relogio = relogio;
        this.limiteOrdensTecnico = limiteOrdensTecnico;
    }

    @Transactional
    public OrdemResponse criar(OrdemRequest requisicao, UsuarioAutenticado autor) {
        var cliente = clienteService.buscarEntidade(requisicao.clienteId());
        var equipamento = equipamentoService.buscarEntidade(requisicao.equipamentoId());
        if (!equipamento.getCliente().getId().equals(cliente.getId())) {
            throw new RequisicaoInvalidaException(
                    "O equipamento informado não pertence ao cliente informado");
        }
        var ordem = new OrdemServico(cliente, equipamento, requisicao.prioridade(),
                requisicao.descricaoProblema().trim(), agora());
        if (requisicao.tecnicoId() != null) {
            ordem.setTecnico(validarTecnico(requisicao.tecnicoId(), null));
        }
        ordens.save(ordem);
        registrarHistorico(ordem, null, StatusOrdem.ABERTA, autor, "Ordem aberta");
        return detalhe(ordem);
    }

    @Transactional(readOnly = true)
    public OrdemResponse buscar(Long id) {
        return detalhe(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public PaginaDTO<OrdemResponse> listar(StatusOrdem status, Prioridade prioridade, Long clienteId,
                                           Long tecnicoId, boolean vencidas, Pageable pageable) {
        var pagina = ordens.buscar(status, prioridade, clienteId, tecnicoId, vencidas,
                agora(), STATUS_NAO_VENCEM, pageable);
        return PaginaDTO.de(pagina.map(o -> OrdemResponse.de(o, totalDe(o.getId()),
                List.of(), List.of(), agora())));
    }

    /**
     * Executa uma transição da máquina de estados com as guardas de negócio:
     * AGUARDANDO_APROVACAO exige orçamento com itens; EM_REPARO exige aprovação
     * registrada; CANCELADA devolve o estoque das peças ao inventário.
     */
    @Transactional
    public OrdemResponse transicionar(Long id, TransicaoRequest requisicao, UsuarioAutenticado autor) {
        var ordem = buscarEntidade(id);
        StatusOrdem de = ordem.getStatus();
        StatusOrdem para = requisicao.para();

        if (!de.podeIrPara(para)) {
            throw new TransicaoInvalidaException(de, para);
        }
        if (para == StatusOrdem.AGUARDANDO_APROVACAO && itens.countByOrdemId(id) == 0) {
            throw new ConflitoException(
                    "Não é possível aguardar aprovação sem orçamento: adicione ao menos um item");
        }
        if (para == StatusOrdem.EM_REPARO && !ordem.isOrcamentoAprovado()) {
            throw new ConflitoException(
                    "O reparo só pode começar após a aprovação do orçamento pelo cliente");
        }

        if (requisicao.diagnostico() != null && !requisicao.diagnostico().isBlank()) {
            ordem.setDiagnostico(requisicao.diagnostico().trim());
        }
        switch (para) {
            case PRONTA -> ordem.setConcluidaEm(agora());
            case ENTREGUE -> ordem.setEntregueEm(agora());
            case CANCELADA -> {
                ordem.setCanceladaEm(agora());
                estornarEstoque(ordem);
            }
            case EM_DIAGNOSTICO -> {
                if (de == StatusOrdem.AGUARDANDO_APROVACAO) {
                    ordem.limparAprovacao();
                }
            }
            default -> {
                // demais transições não têm efeito colateral
            }
        }
        ordem.setStatus(para);
        registrarHistorico(ordem, de, para, autor, requisicao.observacao());
        return detalhe(ordem);
    }

    /** Registra a aprovação do orçamento pelo cliente (pré-requisito do reparo). */
    @Transactional
    public OrdemResponse aprovarOrcamento(Long id, AprovarOrcamentoRequest requisicao,
                                          UsuarioAutenticado autor) {
        var ordem = buscarEntidade(id);
        if (ordem.getStatus() != StatusOrdem.AGUARDANDO_APROVACAO) {
            throw new ConflitoException(
                    "A aprovação só pode ser registrada com a ordem em AGUARDANDO_APROVACAO (atual: %s)"
                            .formatted(ordem.getStatus()));
        }
        if (itens.countByOrdemId(id) == 0) {
            throw new ConflitoException("Não há orçamento para aprovar: a ordem não possui itens");
        }
        ordem.registrarAprovacao(requisicao.aprovadoPor().trim(), agora());
        registrarHistorico(ordem, ordem.getStatus(), ordem.getStatus(), autor,
                "Orçamento aprovado por: " + requisicao.aprovadoPor().trim());
        return detalhe(ordem);
    }

    @Transactional
    public OrdemResponse atribuirTecnico(Long id, Long tecnicoId, UsuarioAutenticado autor) {
        var ordem = buscarEntidade(id);
        if (ordem.getStatus().terminal()) {
            throw new ConflitoException("Ordem em estado final não pode receber técnico");
        }
        var tecnico = validarTecnico(tecnicoId, ordem);
        ordem.setTecnico(tecnico);
        registrarHistorico(ordem, ordem.getStatus(), ordem.getStatus(), autor,
                "Técnico atribuído: " + tecnico.getNome());
        return detalhe(ordem);
    }

    /** Adiciona item ao orçamento; peças baixam o estoque na hora (reserva). */
    @Transactional
    public OrdemResponse adicionarItem(Long ordemId, ItemRequest requisicao) {
        var ordem = buscarEntidade(ordemId);
        garantirOrcamentoEditavel(ordem);

        ItemOrcamento item;
        if (requisicao.tipo() == TipoItem.PECA) {
            if (requisicao.pecaId() == null) {
                throw new RequisicaoInvalidaException("Itens do tipo PECA exigem pecaId");
            }
            var peca = pecaService.buscarEntidade(requisicao.pecaId());
            if (!peca.baixarEstoque(requisicao.quantidade())) {
                throw new ConflitoException("Estoque insuficiente para a peça %s (disponível: %d, solicitado: %d)"
                        .formatted(peca.getCodigo(), peca.getEstoque(), requisicao.quantidade()));
            }
            String descricao = requisicao.descricao() == null || requisicao.descricao().isBlank()
                    ? peca.getNome() : requisicao.descricao().trim();
            item = new ItemOrcamento(ordem, TipoItem.PECA, descricao, peca,
                    requisicao.quantidade(), peca.getPreco(), agora());
        } else {
            if (requisicao.descricao() == null || requisicao.descricao().isBlank()) {
                throw new RequisicaoInvalidaException("Itens do tipo SERVICO exigem descrição");
            }
            if (requisicao.precoUnitario() == null) {
                throw new RequisicaoInvalidaException("Itens do tipo SERVICO exigem precoUnitario");
            }
            item = new ItemOrcamento(ordem, TipoItem.SERVICO, requisicao.descricao().trim(), null,
                    requisicao.quantidade(), requisicao.precoUnitario(), agora());
        }
        itens.save(item);
        // orçamento mudou: aprovação anterior (se houver) não cobre o novo total
        if (ordem.isOrcamentoAprovado()) {
            ordem.limparAprovacao();
        }
        return detalhe(ordem);
    }

    /** Remove item do orçamento e devolve o estoque, se for peça. */
    @Transactional
    public OrdemResponse removerItem(Long ordemId, Long itemId) {
        var ordem = buscarEntidade(ordemId);
        garantirOrcamentoEditavel(ordem);
        var item = itens.findById(itemId)
                .filter(i -> i.getOrdem().getId().equals(ordemId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Item do orçamento", itemId));
        if (item.getTipo() == TipoItem.PECA && item.getPeca() != null) {
            item.getPeca().devolverEstoque(item.getQuantidade());
        }
        itens.delete(item);
        if (ordem.isOrcamentoAprovado()) {
            ordem.limparAprovacao();
        }
        return detalhe(ordem);
    }

    @Transactional(readOnly = true)
    public OrdemServico buscarEntidade(Long id) {
        return ordens.buscarDetalhada(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ordem de serviço", id));
    }

    private void garantirOrcamentoEditavel(OrdemServico ordem) {
        if (!ordem.getStatus().orcamentoEditavel()) {
            throw new ConflitoException(
                    "O orçamento não pode ser alterado com a ordem em %s".formatted(ordem.getStatus()));
        }
    }

    private void estornarEstoque(OrdemServico ordem) {
        itens.findByOrdemIdOrderByIdAsc(ordem.getId()).stream()
                .filter(i -> i.getTipo() == TipoItem.PECA && i.getPeca() != null)
                .forEach(i -> i.getPeca().devolverEstoque(i.getQuantidade()));
    }

    private Usuario validarTecnico(Long tecnicoId, OrdemServico ordemAtual) {
        var tecnico = usuarios.findById(tecnicoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", tecnicoId));
        if (tecnico.getPapel() != Papel.TECNICO) {
            throw new RequisicaoInvalidaException(
                    "O usuário %s não é técnico (papel atual: %s)".formatted(tecnico.getNome(), tecnico.getPapel()));
        }
        if (!tecnico.isAtivo()) {
            throw new ConflitoException("O técnico %s está inativo".formatted(tecnico.getNome()));
        }
        boolean jaResponsavel = ordemAtual != null && ordemAtual.getTecnico() != null
                && ordemAtual.getTecnico().getId().equals(tecnicoId);
        if (!jaResponsavel) {
            long ativas = ordens.countByTecnicoIdAndStatusIn(tecnicoId, STATUS_ATIVOS);
            if (ativas >= limiteOrdensTecnico) {
                throw new ConflitoException(
                        "O técnico %s já está com %d ordens ativas (limite: %d)"
                                .formatted(tecnico.getNome(), ativas, limiteOrdensTecnico));
            }
        }
        return tecnico;
    }

    private void registrarHistorico(OrdemServico ordem, StatusOrdem de, StatusOrdem para,
                                    UsuarioAutenticado autor, String observacao) {
        Usuario usuario = autor == null || autor.id() == null
                ? null
                : usuarios.findById(autor.id()).orElse(null);
        historico.save(new HistoricoTransicao(ordem, de, para, usuario,
                observacao == null || observacao.isBlank() ? null : observacao.trim(), agora()));
    }

    private BigDecimal totalDe(Long ordemId) {
        return itens.findByOrdemIdOrderByIdAsc(ordemId).stream()
                .map(ItemOrcamento::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private OrdemResponse detalhe(OrdemServico ordem) {
        var listaItens = itens.findByOrdemIdOrderByIdAsc(ordem.getId());
        BigDecimal total = listaItens.stream()
                .map(ItemOrcamento::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        var listaHistorico = historico.findByOrdemIdOrderByCriadoEmAscIdAsc(ordem.getId());
        return OrdemResponse.de(ordem, total,
                listaItens.stream().map(ItemResponse::de).toList(),
                listaHistorico.stream().map(HistoricoResponse::de).toList(),
                agora());
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(relogio);
    }
}
