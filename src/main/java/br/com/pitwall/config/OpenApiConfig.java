package br.com.pitwall.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Documentação Swagger/OpenAPI, disponível em /docs. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI pitwallOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("PitWall API")
                        .version("1.0.0")
                        .description("""
                                API REST para **construtoras de Fórmula 1 acompanharem o desempenho dos seus pilotos**. \
                                Analisa 2 corridas com 3 equipes (Mercedes, Haas e Audi) e 2 pilotos por equipe: \
                                telemetria por volta, estoque de pneus, \
                                pit stop transacional e análise de ritmo (melhor volta, volta ideal e degradação).

                                **Como testar:** faça `POST /api/auth/login`, copie o `token` e clique em **Authorize**. \
                                O cadastro público cria usuários `ENGENHEIRO`; escrita nos cadastros exige `ADMIN`."""))
                .servers(List.of(new Server().url("/").description("Servidor atual")))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
