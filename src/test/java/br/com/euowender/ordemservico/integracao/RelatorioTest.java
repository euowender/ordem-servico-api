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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RelatorioTest extends BaseTest {

    @Autowired ClienteRepository clientes;
    @Autowired EquipamentoRepository equipamentos;
    @Autowired PecaRepository pecas;
    @Autowired OrdemServicoRepository ordens;
    @Autowired ItemOrcamentoRepository itens;

    String admin;
    Cliente cliente;
    Equipamento equipamento;
    Peca peca;

    @BeforeEach
    void preparar() throws Exception {
        criarUsuario("admin@teste.local", Papel.ADMIN);
        admin = bearer("admin@teste.local");
        var agora = LocalDateTime.now();
        cliente = clientes.save(new Cliente("Maria", TipoCliente.PF, "52998224725", null, null, null, agora));
        equipamento = equipamentos.save(new Equipamento(cliente, "Notebook", "Dell", "X", null, null, agora));
        peca = pecas.save(new Peca("SSD-512", "SSD 512GB", new BigDecimal("289.90"), 10, agora));
    }

    private OrdemServico novaOrdem(StatusOrdem status, LocalDateTime abertaEm) {
        var ordem = new OrdemServico(cliente, equipamento, Prioridade.ALTA, "Problema", abertaEm);
        ordem.setStatus(status);
        return ordens.save(ordem);
    }

    @Test
    void ordensPorStatusIncluiZeros() throws Exception {
        novaOrdem(StatusOrdem.ABERTA, LocalDateTime.now());
        novaOrdem(StatusOrdem.ABERTA, LocalDateTime.now());
        novaOrdem(StatusOrdem.EM_REPARO, LocalDateTime.now());

        mvc.perform(get("/api/relatorios/ordens-por-status").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[?(@.status=='ABERTA')].total", org.hamcrest.Matchers.hasItem(2)))
                .andExpect(jsonPath("$[?(@.status=='EM_REPARO')].total", org.hamcrest.Matchers.hasItem(1)))
                .andExpect(jsonPath("$[?(@.status=='ENTREGUE')].total", org.hamcrest.Matchers.hasItem(0)));
    }

    @Test
    void slaVencidasListaApenasAtrasadasEmAndamento() throws Exception {
        novaOrdem(StatusOrdem.EM_REPARO, LocalDateTime.now().minusDays(3)); // ALTA: SLA 24h → vencida
        novaOrdem(StatusOrdem.ABERTA, LocalDateTime.now());                  // dentro do prazo
        var entregueAntiga = novaOrdem(StatusOrdem.ENTREGUE, LocalDateTime.now().minusDays(10));
        entregueAntiga.setEntregueEm(LocalDateTime.now().minusDays(9));

        mvc.perform(get("/api/relatorios/sla-vencidas").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].clienteNome").value("Maria"))
                .andExpect(jsonPath("$[0].horasAtraso").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    void tempoMedioReparoCalculaMediaDasConcluidas() throws Exception {
        var o1 = novaOrdem(StatusOrdem.PRONTA, LocalDateTime.of(2026, 12, 1, 8, 0));
        o1.setConcluidaEm(LocalDateTime.of(2026, 12, 1, 20, 0)); // 12h
        var o2 = novaOrdem(StatusOrdem.ENTREGUE, LocalDateTime.of(2026, 12, 2, 8, 0));
        o2.setConcluidaEm(LocalDateTime.of(2026, 12, 3, 8, 0));  // 24h

        mvc.perform(get("/api/relatorios/tempo-medio-reparo")
                        .param("inicio", "2026-12-01T00:00:00")
                        .param("fim", "2026-12-31T00:00:00")
                        .header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordensConcluidas").value(2))
                .andExpect(jsonPath("$.tempoMedioHoras").value(18.0));
    }

    @Test
    void periodoInvalidoRetorna400() throws Exception {
        mvc.perform(get("/api/relatorios/faturamento")
                        .param("inicio", "2026-12-31T00:00:00")
                        .param("fim", "2026-12-01T00:00:00")
                        .header("Authorization", admin))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pecasMaisUsadasOrdenaPorQuantidade() throws Exception {
        var ordem = novaOrdem(StatusOrdem.EM_REPARO, LocalDateTime.now());
        itens.save(new ItemOrcamento(ordem, TipoItem.PECA, "SSD", peca, 3, peca.getPreco(), LocalDateTime.now()));
        var outra = pecas.save(new Peca("RAM-16", "Memória 16GB", new BigDecimal("219.00"), 5, LocalDateTime.now()));
        itens.save(new ItemOrcamento(ordem, TipoItem.PECA, "Memória", outra, 1, outra.getPreco(), LocalDateTime.now()));

        mvc.perform(get("/api/relatorios/pecas-mais-usadas").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("SSD-512"))
                .andExpect(jsonPath("$[0].quantidadeTotal").value(3))
                .andExpect(jsonPath("$[1].codigo").value("RAM-16"));
    }
}
