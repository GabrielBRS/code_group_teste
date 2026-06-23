package org.sgt.ai.backend.smartfinance.codegroupteste.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracao do OpenAPI / Swagger.
 *
 * Declara o esquema de seguranca HTTP Basic para que o "Authorize" do
 * Swagger UI permita enviar as credenciais em memoria definidas em
 * {@link SecurityConfig}.
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "basicAuth";

    @Bean
    public OpenAPI portfolioOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Portfolio de Projetos - API")
                        .description("""
                                API de gerenciamento do portfolio de projetos:
                                CRUD de projetos, classificacao dinamica de risco,
                                fluxo de status, alocacao de membros e relatorio
                                resumido do portfolio.
                                """)
                        .version("0.0.1-SNAPSHOT")
                        .contact(new Contact().name("Equipe de Engenharia"))
                        .license(new License().name("Proprietary")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME,
                                new SecurityScheme()
                                        .name(SECURITY_SCHEME_NAME)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("basic")));
    }
}
