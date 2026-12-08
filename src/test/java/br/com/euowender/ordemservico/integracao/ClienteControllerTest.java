package br.com.euowender.ordemservico.integracao;

import br.com.euowender.ordemservico.dominio.Papel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ClienteControllerTest extends BaseTest {

    String atendente;

    @BeforeEach
    void preparar() throws Exception {
        criarUsuario("atendente@teste.local", Papel.ATENDENTE);
        atendente = bearer("atendente@teste.local");
    }

    @Test
    void documentoInvalidoRetorna400ComCampos() throws Exception {
        mvc.perform(post("/api/clientes").header("Authorization", atendente)
                        .contentType("application/json")
                        .content("""
                                {"nome":"Maria","tipo":"PF","documento":"52998224724"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.campos.documento").exists());
    }

    @Test
    void nomeAusenteRetorna400() throws Exception {
        mvc.perform(post("/api/clientes").header("Authorization", atendente)
                        .contentType("application/json")
                        .content("""
                                {"tipo":"PF","documento":"52998224725"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists());
    }

    @Test
    void documentoDuplicadoRetorna409() throws Exception {
        String corpo = """
                {"nome":"Maria","tipo":"PF","documento":"52998224725"}
                """;
        mvc.perform(post("/api/clientes").header("Authorization", atendente)
                        .contentType("application/json").content(corpo))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/clientes").header("Authorization", atendente)
                        .contentType("application/json").content(corpo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("documento")));
    }

    @Test
    void clienteInexistenteRetorna404() throws Exception {
        mvc.perform(get("/api/clientes/999999").header("Authorization", atendente))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void listagemComPaginacaoEFiltroPorNome() throws Exception {
        mvc.perform(post("/api/clientes").header("Authorization", atendente)
                        .contentType("application/json")
                        .content("""
                                {"nome":"Ana Beatriz","tipo":"PF","documento":"11144477735"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/clientes").header("Authorization", atendente)
                        .contentType("application/json")
                        .content("""
                                {"nome":"Bruno Costa","tipo":"PF","documento":"39053344705"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/clientes").param("nome", "ana").header("Authorization", atendente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo", hasSize(1)))
                .andExpect(jsonPath("$.conteudo[0].nome").value("Ana Beatriz"))
                .andExpect(jsonPath("$.totalElementos").value(1));
    }
}
