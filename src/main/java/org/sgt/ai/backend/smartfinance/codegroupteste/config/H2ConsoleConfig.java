package org.sgt.ai.backend.smartfinance.codegroupteste.config;

import jakarta.servlet.Servlet;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Registra o H2 Console manualmente, pois a auto-config via
 * spring.h2.console nao dispara de forma confiavel no Spring Boot 4.
 * Restrito ao perfil dev (H2 in-memory).
 *
 * O servlet e instanciado por reflection (Class.forName) porque o H2
 * esta declarado como runtimeOnly no build — a classe JakartaWebServlet
 * nao existe no classpath de compilacao, so em runtime.
 */
@Configuration
@Profile("dev")
public class H2ConsoleConfig {

    @Bean
    ServletRegistrationBean<Servlet> h2ConsoleServlet() throws Exception {
        Servlet servlet = (Servlet) Class
                .forName("org.h2.server.web.JakartaWebServlet")
                .getDeclaredConstructor()
                .newInstance();

        ServletRegistrationBean<Servlet> registration =
                new ServletRegistrationBean<>(servlet, "/h2-console/*");
        registration.setLoadOnStartup(1);
        registration.addInitParameter("webAllowOthers", "true");
        return registration;
    }
}