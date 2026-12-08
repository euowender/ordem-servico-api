package br.com.euowender.ordemservico.servico;

import br.com.euowender.ordemservico.dominio.Cliente;
import br.com.euowender.ordemservico.dominio.Equipamento;
import br.com.euowender.ordemservico.dominio.HistoricoTransicao;
import br.com.euowender.ordemservico.dominio.ItemOrcamento;
import br.com.euowender.ordemservico.dominio.OrdemServico;
import br.com.euowender.ordemservico.dominio.Papel;
import br.com.euowender.ordemservico.dominio.Peca;
import br.com.euowender.ordemservico.dominio.Prioridade;
import br.com.euowender.ordemservico.dominio.StatusOrdem;
import br.com.euowender.ordemservico.dominio.TipoCliente;
import br.com.euowender.ordemservico.dominio.TipoItem;
import br.com.euowender.ordemservico.dominio.Usuario;
import br.com.euowender.ordemservico.dto.AprovarOrcamentoRequest;
import br.com.euowender.ordemservico.dto.ItemRequest;
import br.com.euowender.ordemservico.dto.OrdemRequest;
import br.com.euowender.ordemservico.dto.TransicaoRequest;
import br.com.euowender.ordemservico.excecao.ConflitoException;
import br.com.euowender.ordemservico.excecao.RequisicaoInvalidaException;
import br.com.euowender.ordemservico.excecao.TransicaoInvalidaException;
import br.com.euowender.ordemservico.repositorio.HistoricoTransicaoRepository;
import br.com.euowender.ordemservico.repositorio.ItemOrcamentoRepository;
import br.com.euowender.ordemservico.repositorio.OrdemServicoRepository;
import br.com.euowender.ordemservico.repositorio.UsuarioRepository;
import br.com.euowender.ordemservico.seguranca.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrdemServicoServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 8, 10, 0);

    @Mock OrdemServicoRepository ordens;
    @Mock ItemOrcamentoRepository itens;
    @Mock HistoricoTransicaoRepository historico;
    @Mock UsuarioRepository usuarios;
    @Mock ClienteService clienteService;
    @Mock EquipamentoService equipamentoService;
    @Mock PecaService pecaService;

    OrdemServicoService servico;
    Cliente cliente;
    Equipamento equipamento;
    Usuario tecnico;
    UsuarioAutenticado autor;

    @BeforeEach
    void preparar() {
        Clock relogio = Clock.fixed(AGORA.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        servico = new OrdemServicoService(ordens, itens, historico, usuarios,
                clienteService, equipamentoService, pecaService, relogio, 5);
        cliente = new Cliente("Maria", TipoCliente.PF, "52998224725", null, null, null, AGORA);
        setId(cliente, 1L);
        equipamento = new Equipamento(cliente, "Notebook", "Dell", "Inspiron", "SN1", null, AGORA);
        setId(equipamento, 2L);
        tecnico = new Usuario("Técnico", "tec@exemplo.com", "hash", Papel.TECNICO, AGORA);
        setId(tecnico, 3L);
        autor = new UsuarioAutenticado(3L, "tec@exemplo.com", "Técnico", Papel.TECNICO);
        lenient().when(usuarios.findById(3L)).thenReturn(Optional.of(tecnico));
        lenient().when(itens.findByOrdemIdOrderByIdAsc(any())).thenReturn(List.of());
        lenient().when(historico.findByOrdemIdOrderByCriadoEmAscIdAsc(any())).thenReturn(List.of());
    }

    private void setId(Object entidade, Long id) {
        try {
            var campo = entidade.getClass().getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(entidade, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private OrdemServico ordemEm(StatusOrdem status) {
        var ordem = new OrdemServico(cliente, equipamento, Prioridade.CRITICA, "Não liga", AGORA);
        setId(ordem, 10L);
        ordem.setStatus(status);
        when(ordens.buscarDetalhada(10L)).thenReturn(Optional.of(ordem));
        return ordem;
    }

    @Test
    void criarDefinePrazoSlaPelaPrioridadeERegistraHistorico() {
        when(clienteService.buscarEntidade(1L)).thenReturn(cliente);
        when(equipamentoService.buscarEntidade(2L)).thenReturn(equipamento);
        when(ordens.save(any())).thenAnswer(inv -> {
            var o = inv.getArgument(0, OrdemServico.class);
            setId(o, 10L);
            return o;
        });

        var resposta = servico.criar(
                new OrdemRequest(1L, 2L, null, Prioridade.CRITICA, "Não liga"), autor);

        assertThat(resposta.status()).isEqualTo(StatusOrdem.ABERTA);
        assertThat(resposta.prazoSla()).isEqualTo(AGORA.plusHours(8));
        assertThat(resposta.numero()).isEqualTo("OS-000010");
        var captor = ArgumentCaptor.forClass(HistoricoTransicao.class);
        verify(historico).save(captor.capture());
        assertThat(captor.getValue().getParaStatus()).isEqualTo(StatusOrdem.ABERTA);
        assertThat(captor.getValue().getDeStatus()).isNull();
    }

    @Test
    void criarComEquipamentoDeOutroClienteFalha() {
        var outro = new Cliente("Outro", TipoCliente.PF, "11144477735", null, null, null, AGORA);
        setId(outro, 99L);
        when(clienteService.buscarEntidade(99L)).thenReturn(outro);
        when(equipamentoService.buscarEntidade(2L)).thenReturn(equipamento);

        assertThatThrownBy(() -> servico.criar(
                new OrdemRequest(99L, 2L, null, Prioridade.MEDIA, "Problema"), autor))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("não pertence");
    }

    @Test
    void transicaoInvalidaRetornaConflitoComProximosEstados() {
        ordemEm(StatusOrdem.ABERTA);
        assertThatThrownBy(() -> servico.transicionar(10L,
                new TransicaoRequest(StatusOrdem.ENTREGUE, null, null), autor))
                .isInstanceOf(TransicaoInvalidaException.class)
                .hasMessageContaining("EM_DIAGNOSTICO");
    }

    @Test
    void aguardandoAprovacaoSemItensFalha() {
        ordemEm(StatusOrdem.EM_DIAGNOSTICO);
        when(itens.countByOrdemId(10L)).thenReturn(0L);
        assertThatThrownBy(() -> servico.transicionar(10L,
                new TransicaoRequest(StatusOrdem.AGUARDANDO_APROVACAO, null, null), autor))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("orçamento");
    }

    @Test
    void reparoSemAprovacaoFalha() {
        ordemEm(StatusOrdem.AGUARDANDO_APROVACAO);
        assertThatThrownBy(() -> servico.transicionar(10L,
                new TransicaoRequest(StatusOrdem.EM_REPARO, null, null), autor))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("aprovação");
    }

    @Test
    void aprovarForaDeAguardandoFalha() {
        ordemEm(StatusOrdem.EM_DIAGNOSTICO);
        assertThatThrownBy(() -> servico.aprovarOrcamento(10L,
                new AprovarOrcamentoRequest("Maria — telefone"), autor))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("AGUARDANDO_APROVACAO");
    }

    @Test
    void aprovarRegistraQuemEAprovacaoLiberaReparo() {
        var ordem = ordemEm(StatusOrdem.AGUARDANDO_APROVACAO);
        when(itens.countByOrdemId(10L)).thenReturn(1L);

        var resposta = servico.aprovarOrcamento(10L, new AprovarOrcamentoRequest("Maria — WhatsApp"), autor);
        assertThat(resposta.orcamentoAprovado()).isTrue();
        assertThat(resposta.aprovadoPor()).isEqualTo("Maria — WhatsApp");

        var reparo = servico.transicionar(10L, new TransicaoRequest(StatusOrdem.EM_REPARO, null, null), autor);
        assertThat(reparo.status()).isEqualTo(StatusOrdem.EM_REPARO);
        assertThat(ordem.getStatus()).isEqualTo(StatusOrdem.EM_REPARO);
    }

    @Test
    void voltarParaDiagnosticoLimpaAprovacao() {
        var ordem = ordemEm(StatusOrdem.AGUARDANDO_APROVACAO);
        ordem.registrarAprovacao("Maria", AGORA);
        var resposta = servico.transicionar(10L,
                new TransicaoRequest(StatusOrdem.EM_DIAGNOSTICO, "Cliente pediu revisão", null), autor);
        assertThat(resposta.orcamentoAprovado()).isFalse();
        assertThat(resposta.aprovadoPor()).isNull();
    }

    @Test
    void prontaMarcaConclusaoEEntregueMarcaEntrega() {
        var ordem = ordemEm(StatusOrdem.EM_REPARO);
        var pronta = servico.transicionar(10L, new TransicaoRequest(StatusOrdem.PRONTA, null, null), autor);
        assertThat(pronta.concluidaEm()).isEqualTo(AGORA);
        var entregue = servico.transicionar(10L, new TransicaoRequest(StatusOrdem.ENTREGUE, null, null), autor);
        assertThat(entregue.entregueEm()).isEqualTo(AGORA);
        assertThat(ordem.getStatus()).isEqualTo(StatusOrdem.ENTREGUE);
    }

    @Test
    void adicionarPecaBaixaEstoqueECalculaTotal() {
        var ordem = ordemEm(StatusOrdem.EM_DIAGNOSTICO);
        var peca = new Peca("SSD-512", "SSD 512GB", new BigDecimal("289.90"), 3, AGORA);
        setId(peca, 7L);
        when(pecaService.buscarEntidade(7L)).thenReturn(peca);
        var itemSalvo = new ItemOrcamento(ordem, TipoItem.PECA, "SSD 512GB", peca, 2, peca.getPreco(), AGORA);
        when(itens.save(any())).thenReturn(itemSalvo);
        when(itens.findByOrdemIdOrderByIdAsc(10L)).thenReturn(List.of(itemSalvo));

        var resposta = servico.adicionarItem(10L, new ItemRequest(TipoItem.PECA, null, 7L, 2, null));

        assertThat(peca.getEstoque()).isEqualTo(1);
        assertThat(resposta.totalOrcamento()).isEqualByComparingTo("579.80");
    }

    @Test
    void adicionarPecaSemEstoqueFalha() {
        ordemEm(StatusOrdem.EM_DIAGNOSTICO);
        var peca = new Peca("SSD-512", "SSD 512GB", new BigDecimal("289.90"), 1, AGORA);
        setId(peca, 7L);
        when(pecaService.buscarEntidade(7L)).thenReturn(peca);

        assertThatThrownBy(() -> servico.adicionarItem(10L,
                new ItemRequest(TipoItem.PECA, null, 7L, 2, null)))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("Estoque insuficiente");
        assertThat(peca.getEstoque()).isEqualTo(1);
    }

    @Test
    void adicionarItemComReparoEmAndamentoFalha() {
        ordemEm(StatusOrdem.EM_REPARO);
        assertThatThrownBy(() -> servico.adicionarItem(10L,
                new ItemRequest(TipoItem.SERVICO, "Limpeza", null, 1, new BigDecimal("80.00"))))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("orçamento");
    }

    @Test
    void itemServicoSemPrecoFalha() {
        ordemEm(StatusOrdem.ABERTA);
        assertThatThrownBy(() -> servico.adicionarItem(10L,
                new ItemRequest(TipoItem.SERVICO, "Limpeza", null, 1, null)))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    void cancelarDevolveEstoqueDasPecas() {
        var ordem = ordemEm(StatusOrdem.EM_REPARO);
        var peca = new Peca("SSD-512", "SSD 512GB", new BigDecimal("289.90"), 1, AGORA);
        setId(peca, 7L);
        var item = new ItemOrcamento(ordem, TipoItem.PECA, "SSD", peca, 2, peca.getPreco(), AGORA);
        when(itens.findByOrdemIdOrderByIdAsc(10L)).thenReturn(List.of(item));

        var resposta = servico.transicionar(10L, new TransicaoRequest(StatusOrdem.CANCELADA, "Cliente desistiu", null), autor);

        assertThat(resposta.status()).isEqualTo(StatusOrdem.CANCELADA);
        assertThat(resposta.canceladaEm()).isEqualTo(AGORA);
        assertThat(peca.getEstoque()).isEqualTo(3);
    }

    @Test
    void atribuirTecnicoRespeitaLimiteSimultaneo() {
        ordemEm(StatusOrdem.ABERTA);
        when(usuarios.findById(3L)).thenReturn(Optional.of(tecnico));
        when(ordens.countByTecnicoIdAndStatusIn(eq(3L), anyList())).thenReturn(5L);

        assertThatThrownBy(() -> servico.atribuirTecnico(10L, 3L, autor))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("limite");
    }

    @Test
    void atribuirNaoTecnicoFalha() {
        ordemEm(StatusOrdem.ABERTA);
        var atendente = new Usuario("Atendente", "a@exemplo.com", "hash", Papel.ATENDENTE, AGORA);
        setId(atendente, 4L);
        when(usuarios.findById(4L)).thenReturn(Optional.of(atendente));

        assertThatThrownBy(() -> servico.atribuirTecnico(10L, 4L, autor))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("não é técnico");
    }

    @Test
    void diagnosticoEhRegistradoNaTransicao() {
        ordemEm(StatusOrdem.ABERTA);
        var resposta = servico.transicionar(10L,
                new TransicaoRequest(StatusOrdem.EM_DIAGNOSTICO, null, "Placa-mãe sem tensão"), autor);
        assertThat(resposta.diagnostico()).isEqualTo("Placa-mãe sem tensão");
    }
}
