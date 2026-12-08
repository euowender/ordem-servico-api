package br.com.euowender.ordemservico.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ordemServicoOpenApi() {
        String esquema = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("Ordem de Serviço API")
                        .version("1.0.0")
                        .description("""
                                API REST de gestão de ordens de serviço para assistência técnica de TI:
                                clientes, equipamentos, orçamento com peças e estoque, máquina de estados
                                auditável, SLA por prioridade e relatórios. Erros seguem RFC 7807 (ProblemDetail).
                                Faça login em POST /api/auth/login e envie o token como Bearer.""")
                        .contact(new Contact().name("Wender Rocha de Oliveira")))
                .addSecurityItem(new SecurityRequirement().addList(esquema))
                .components(new Components().addSecuritySchemes(esquema, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
