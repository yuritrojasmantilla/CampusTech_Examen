package cp.campus.campusTechHub.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

        @Bean
        public OpenAPI campusTechHubOpenAPI() {
                return new OpenAPI()
                        .info(new Info()
                                .title("CampusTechHub API")
                                .version("1.0.0")
                                .description("REST API for managing technology workshops and mentoring activities. "
                                        + "It supports user administration, workshop management, and enrollments, "
                                        + "including registration, cancellation, and enrollment history."))
                        .components(new Components()
                                .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")))
                        .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
        }
}