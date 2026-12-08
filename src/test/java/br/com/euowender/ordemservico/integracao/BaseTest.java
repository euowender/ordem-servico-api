package br.com.euowender.ordemservico.integracao;

import br.com.euowender.ordemservico.dominio.Papel;
import br.com.euowender.ordemservico.dominio.Usuario;
import br.com.euowender.ordemservico.repositorio.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import jakarta.servlet.Filter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base dos testes de integração: contexto Spring completo (H2 + Flyway),
 * MockMvc com a cadeia de segurança real e rollback transacional por teste.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
public abstract class BaseTest {

    protected static final String SENHA = "senha123";

    @Autowired
    protected WebApplicationContext contexto;

    @Autowired
    protected UsuarioRepository usuarios;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    protected Filter springSecurityFilterChain;

    protected MockMvc mvc;

    @BeforeEach
    void prepararMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .addFilters(springSecurityFilterChain)
                .build();
    }

    protected Usuario criarUsuario(String email, Papel papel) {
        return usuarios.save(new Usuario("Usuário " + papel, email,
                passwordEncoder.encode(SENHA), papel, LocalDateTime.now()));
    }

    protected String token(String email) throws Exception {
        String corpo = mvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("""
                                {"email":"%s","senha":"%s"}
                                """.formatted(email, SENHA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.token");
    }

    protected String bearer(String email) throws Exception {
        return "Bearer " + token(email);
    }
}
