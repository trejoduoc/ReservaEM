package com.sebatrejo.resem.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI reservaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ReSEM Reservas API")
                        .version("0.1.0")
                        .description("API de reservas respaldada por Cloud Firestore y autenticación Firebase."))
                .components(new Components().addSecuritySchemes("firebaseBearer", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("Firebase ID Token")))
                .addSecurityItem(new SecurityRequirement().addList("firebaseBearer"));
    }
}