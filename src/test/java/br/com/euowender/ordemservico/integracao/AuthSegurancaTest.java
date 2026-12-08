package br.com.euowender.ordemservico.integracao;

import br.com.euowender.ordemservico.dominio.Papel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthSegurancaTest extends BaseTest {

    @BeforeEach
    void usuarios() {
        criarUsuario("admin@teste.local", Papel.ADMIN);
        criarUsuario("tecnico@teste.local", Papel.TECNICO);
        criarUsuario("atendente@teste.local", Papel.ATENDENTE);
    }

    @Test
    void loginComCredenciaisValidasRetornaJwt() throws Exception {
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("""
                                {"email":"admin@teste.local","senha":"senha123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.papel").value("ADMIN"));
    }

    @Test
    void loginComSenhaErradaRetorna401ProblemDetail() throws Exception {
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("""
                                {"email":"admin@teste.local","senha":"errada123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.title").value("Não autenticado"));
    }

    @Test
    void loginComEmailInexistenteRetorna401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content("""
                                {"email":"ninguem@teste.local","senha":"senha123"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/api/clientes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void tokenInvalidoRetorna401() throws Exception {
        mvc.perform(get("/api/clientes").header("Authorization", "Bearer token-forjado"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void atendenteNaoCadastraPeca() throws Exception {
        mvc.perform(post("/api/pecas").header("Authorization", bearer("atendente@teste.local"))
                        .contentType("application/json")
                        .content("""
                                {"codigo":"X1","nome":"Peça","preco":10.00,"estoque":1}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void tecnicoNaoCadastraCliente() throws Exception {
        mvc.perform(post("/api/clientes").header("Authorization", bearer("tecnico@teste.local"))
                        .contentType("application/json")
                        .content("""
                                {"nome":"Maria","tipo":"PF","documento":"52998224725"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCadastraPeca() throws Exception {
        mvc.perform(post("/api/pecas").header("Authorization", bearer("admin@teste.local"))
                        .contentType("application/json")
                        .content("""
                                {"codigo":"X1","nome":"Peça","preco":10.00,"estoque":1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("X1"));
    }

    @Test
    void healthEhPublico() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("UP")));
    }
}
