package br.com.euowender.ordemservico.integracao;

import br.com.euowender.ordemservico.dominio.Cliente;
import br.com.euowender.ordemservico.dominio.Equipamento;
import br.com.euowender.ordemservico.dominio.ItemOrcamento;
import br.com.euowender.ordemservico.dominio.OrdemServico;
import br.com.euowender.ordemservico.dominio.Papel;
import br.com.euowender.ordemservico.dominio.Peca;
import br.com.euowender.ordemservico.dominio.Prioridade;
import br.com.euowender.ordemservico.dominio.StatusOrdem;
import br.com.euowender.ordemservico.dominio.TipoCliente;
import br.com.euowender.ordemservico.dominio.TipoItem;
import br.com.euowender.ordemservico.repositorio.ClienteRepository;
import br.com.euowender.ordemservico.repositorio.EquipamentoRepository;
import br.com.euowender.ordemservico.repositorio.ItemOrcamentoRepository;
import br.com.euowender.ordemservico.repositorio.OrdemServicoRepository;
import br.com.euowender.ordemservico.repositorio.PecaRepository;
import br.com.euowender.ordemservico.servico.OrdemServicoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Consultas JPA customizadas contra o H2 real (Flyway aplicado). */
class RepositorioTest extends BaseTest {

    @Autowired ClienteRepository clientes;
    @Autowired EquipamentoRepository equipamentos;
    @Autowired PecaRepository pecas;
    @Autowired OrdemServicoRepository ordens;
    @Autowired ItemOrcamentoRepository itens;

    Cliente cliente;
    Equipamento equipamento;

    @BeforeEach
    void preparar() {
        var agora = LocalDateTime.now();
        cliente = clientes.save(new Cliente("Maria", TipoCliente.PF, "52998224725", null, null, null, agora));
        equipamento = equipamentos.save(new Equipamento(cliente, "Notebook", "Dell", "X", null, null, agora));
    }

    private OrdemServico salvar(StatusOrdem status, LocalDateTime abertaEm) {
        var ordem = new OrdemServico(cliente, equipamento, Prioridade.MEDIA, "Problema", abertaEm);
        ordem.setStatus(status);
        return ordens.save(ordem);
    }

    @Test
    void buscaComFiltroDeVencidas() {
        salvar(StatusOrdem.EM_DIAGNOSTICO, LocalDateTime.now().minusDays(10)); // MEDIA 72h → vencida
        salvar(StatusOrdem.ABERTA, LocalDateTime.now());

        var pagina = ordens.buscar(null, null, null, null, true,
                LocalDateTime.now(), OrdemServicoService.STATUS_NAO_VENCEM, PageRequest.of(0, 10));

        assertThat(pagina.getTotalElements()).isEqualTo(1);
        assertThat(pagina.getContent().get(0).getStatus()).isEqualTo(StatusOrdem.EM_DIAGNOSTICO);
    }

    @Test
    void buscaPorStatusEPrioridade() {
        salvar(StatusOrdem.ABERTA, LocalDateTime.now());
        salvar(StatusOrdem.EM_REPARO, LocalDateTime.now());

        var pagina = ordens.buscar(StatusOrdem.EM_REPARO, Prioridade.MEDIA, null, null, false,
                LocalDateTime.now(), OrdemServicoService.STATUS_NAO_VENCEM, PageRequest.of(0, 10));

        assertThat(pagina.getTotalElements()).isEqualTo(1);
    }

    @Test
    void faturamentoSomaApenasEntreguesNoPeriodo() {
        var peca = pecas.save(new Peca("SSD-512", "SSD", new BigDecimal("100.00"), 5, LocalDateTime.now()));
        var entregue = salvar(StatusOrdem.ENTREGUE, LocalDateTime.now().minusDays(2));
        entregue.setEntregueEm(LocalDateTime.now().minusDays(1));
        itens.save(new ItemOrcamento(entregue, TipoItem.PECA, "SSD", peca, 2, peca.getPreco(), LocalDateTime.now()));
        var emReparo = salvar(StatusOrdem.EM_REPARO, LocalDateTime.now());
        itens.save(new ItemOrcamento(emReparo, TipoItem.PECA, "SSD", peca, 5, peca.getPreco(), LocalDateTime.now()));

        var linhas = ordens.faturamentoNoPeriodo(LocalDateTime.now().minusDays(7),
                LocalDateTime.now().plusDays(1), StatusOrdem.ENTREGUE);

        assertThat(linhas).hasSize(1);
        assertThat(new BigDecimal(linhas.get(0)[0].toString())).isEqualByComparingTo("200.00");
        assertThat(((Number) linhas.get(0)[1]).longValue()).isEqualTo(1);
    }

    @Test
    void contaOrdensAtivasDoTecnico() {
        var tecnico = criarUsuario("tec@teste.local", Papel.TECNICO);
        var o1 = salvar(StatusOrdem.ABERTA, LocalDateTime.now());
        o1.setTecnico(tecnico);
        var o2 = salvar(StatusOrdem.ENTREGUE, LocalDateTime.now());
        o2.setTecnico(tecnico);

        long ativas = ordens.countByTecnicoIdAndStatusIn(tecnico.getId(),
                List.of(StatusOrdem.ABERTA, StatusOrdem.EM_DIAGNOSTICO,
                        StatusOrdem.AGUARDANDO_APROVACAO, StatusOrdem.EM_REPARO));

        assertThat(ativas).isEqualTo(1);
    }

    @Test
    void buscaClientePorNomeParcial() {
        clientes.save(new Cliente("Ana Beatriz", TipoCliente.PF, "11144477735", null, null, null, LocalDateTime.now()));

        var pagina = clientes.buscar("beatriz", null, PageRequest.of(0, 10));

        assertThat(pagina.getTotalElements()).isEqualTo(1);
        assertThat(pagina.getContent().get(0).getNome()).isEqualTo("Ana Beatriz");
    }
}
