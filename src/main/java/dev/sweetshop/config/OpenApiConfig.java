package dev.sweetshop.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI sweetShopOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sweet Shop API")
                        .version("1.0.0")
                        .description("""
                                REST API магазина конфет.
                                Публично доступны только товары; остальные запросы — HTTP Basic.
                                Оформление заказа поддерживает заголовок Idempotency-Key.
                                """)
                        .license(new License().name("MIT")))
                .components(new Components().addSecuritySchemes("basicAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("basic")))
                .addSecurityItem(new SecurityRequirement().addList("basicAuth"));
    }
}
