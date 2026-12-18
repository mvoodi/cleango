package com.cleango.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI description of the REST API with bearer-token authorization. */
@Configuration
public class OpenApiConfig {

  private static final String BEARER = "bearer";

  @Bean
  public OpenAPI cleanGoOpenApi() {
    return new OpenAPI()
        .info(new Info()
            .title("cleanGo API")
            .version("1.0")
            .description("Платформа заказа клининговых услуг по требованию"))
        .addSecurityItem(new SecurityRequirement().addList(BEARER))
        .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
            .type(SecurityScheme.Type.HTTP)
            .scheme(BEARER)
            .bearerFormat("JWT")));
  }
}
