package br.com.euowender.ordemservico.integracao;

import br.com.euowender.ordemservico.dominio.Papel;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fluxo de ponta a ponta: cliente → equipamento → ordem → orçamento → aprovação → reparo → entrega. */
class FluxoCompletoTest extends BaseTest {

    String admin;
    String tecnico;
    String atendente;
    long tecnicoId;

    @BeforeEach
    void preparar() throws Exception {
        criarUsuario("admin@teste.local", Papel.ADMIN);
        tecnicoId = criarUsuario("tecnico@teste.local", Papel.TECNICO).getId();
        criarUsuario("atendente@teste.local", Papel.ATENDENTE);
        admin = bearer("admin@teste.local");
        tecnico = bearer("tecnico@teste.local");
        atendente = bearer("atendente@teste.local");
    }

    private long criarCliente() throws Exception {
        String corpo = mvc.perform(post("/api/clientes").header("Authorization", atendente)
                        .contentType("application/json")
                        .content("""
                                {"nome":"Maria Exemplo","tipo":"PF","documento":"529.982.247-25","email":"maria@exemplo.com"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documento").value("52998224725"))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    private long criarEquipamento(long clienteId) throws Exception {
        String corpo = mvc.perform(post("/api/equipamentos").header("Authorization", atendente)
                        .contentType("application/json")
                        .content("""
                                {"clienteId":%d,"tipo":"Notebook","marca":"Dell","modelo":"Inspiron 15"}
                                """.formatted(clienteId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    private long criarPeca() throws Exception {
        String corpo = mvc.perform(post("/api/pecas").header("Authorization", admin)
                        .contentType("application/json")
                        .content("""
                                {"codigo":"SSD-512","nome":"SSD NVMe 512GB","preco":289.90,"estoque":3}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    private long abrirOrdem(long clienteId, long equipamentoId) throws Exception {
        String corpo = mvc.perform(post("/api/ordens").header("Authorization", atendente)
                        .contentType("application/json")
                        .content("""
                                {"clienteId":%d,"equipamentoId":%d,"tecnicoId":%d,"prioridade":"ALTA","descricaoProblema":"Notebook lento"}
                                """.formatted(clienteId, equipamentoId, tecnicoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ABERTA"))
                .andExpect(jsonPath("$.numero").value(containsString("OS-")))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    private void transicionar(long ordemId, String para, String token) throws Exception {
        mvc.perform(post("/api/ordens/%d/transicoes".formatted(ordemId))
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                                {"para":"%s"}
                                """.formatted(para)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(para));
    }

    @Test
    void fluxoCompletoAteEntregaComBaixaDeEstoqueEFaturamento() throws Exception {
        long clienteId = criarCliente();
        long equipamentoId = criarEquipamento(clienteId);
        long pecaId = criarPeca();
        long ordemId = abrirOrdem(clienteId, equipamentoId);

        transicionar(ordemId, "EM_DIAGNOSTICO", tecnico);

        mvc.perform(post("/api/ordens/%d/itens".formatted(ordemId))
                        .header("Authorization", tecnico)
                        .contentType("application/json")
                        .content("""
                                {"tipo":"PECA","pecaId":%d,"quantidade":1}
                                """.formatted(pecaId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrcamento").value(289.90));

        mvc.perform(post("/api/ordens/%d/itens".formatted(ordemId))
                        .header("Authorization", tecnico)
                        .contentType("application/json")
                        .content("""
                                {"tipo":"SERVICO","descricao":"Troca e clonagem","quantidade":1,"precoUnitario":150.00}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOrcamento").value(439.90));

        // estoque baixou de 3 para 2
        mvc.perform(get("/api/pecas/%d".formatted(pecaId)).header("Authorization", admin))
                .andExpect(jsonPath("$.estoque").value(2));

        transicionar(ordemId, "AGUARDANDO_APROVACAO", tecnico);

        mvc.perform(post("/api/ordens/%d/aprovar-orcamento".formatted(ordemId))
                        .header("Authorization", atendente)
                        .contentType("application/json")
                        .content("""
                                {"aprovadoPor":"Maria — WhatsApp"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orcamentoAprovado").value(true));

        transicionar(ordemId, "EM_REPARO", tecnico);
        transicionar(ordemId, "PRONTA", tecnico);
        transicionar(ordemId, "ENTREGUE", tecnico);

        // histórico auditável: abertura + 5 transições + aprovação
        mvc.perform(get("/api/ordens/%d".formatted(ordemId)).header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.historico", hasSize(7)))
                .andExpect(jsonPath("$.entregueEm").isNotEmpty());

        // faturamento do período inclui a ordem entregue
        mvc.perform(get("/api/relatorios/faturamento")
                        .param("inicio", "2020-01-01T00:00:00")
                        .param("fim", "2030-01-01T00:00:00")
                        .header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(439.90))
                .andExpect(jsonPath("$.ordensEntregues").value(1));
    }

    @Test
    void transicaoInvalidaRetorna409() throws Exception {
        long clienteId = criarCliente();
        long equipamentoId = criarEquipamento(clienteId);
        long ordemId = abrirOrdem(clienteId, equipamentoId);

        mvc.perform(post("/api/ordens/%d/transicoes".formatted(ordemId))
                        .header("Authorization", tecnico)
                        .contentType("application/json")
                        .content("""
                                {"para":"ENTREGUE"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("Transição inválida")));
    }

    @Test
    void reparoSemAprovacaoRetorna409() throws Exception {
        long clienteId = criarCliente();
        long equipamentoId = criarEquipamento(clienteId);
        long ordemId = abrirOrdem(clienteId, equipamentoId);
        transicionar(ordemId, "EM_DIAGNOSTICO", tecnico);
        mvc.perform(post("/api/ordens/%d/itens".formatted(ordemId))
                        .header("Authorization", tecnico)
                        .contentType("application/json")
                        .content("""
                                {"tipo":"SERVICO","descricao":"Diagnóstico avançado","quantidade":1,"precoUnitario":80.00}
                                """))
                .andExpect(status().isOk());
        transicionar(ordemId, "AGUARDANDO_APROVACAO", tecnico);

        mvc.perform(post("/api/ordens/%d/transicoes".formatted(ordemId))
                        .header("Authorization", tecnico)
                        .contentType("application/json")
                        .content("""
                                {"para":"EM_REPARO"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("aprovação")));
    }

    @Test
    void pecaSemEstoqueRetorna409() throws Exception {
        long clienteId = criarCliente();
        long equipamentoId = criarEquipamento(clienteId);
        long pecaId = criarPeca();
        long ordemId = abrirOrdem(clienteId, equipamentoId);

        mvc.perform(post("/api/ordens/%d/itens".formatted(ordemId))
                        .header("Authorization", tecnico)
                        .contentType("application/json")
                        .content("""
                                {"tipo":"PECA","pecaId":%d,"quantidade":99}
                                """.formatted(pecaId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("Estoque insuficiente")));
    }

    @Test
    void ordemInexistenteRetorna404ProblemDetail() throws Exception {
        mvc.perform(get("/api/ordens/999999").header("Authorization", admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"));
    }
}
