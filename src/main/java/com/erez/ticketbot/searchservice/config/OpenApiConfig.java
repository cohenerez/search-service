package com.erez.ticketbot.searchservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI searchServiceAPI() {
        Info info = new Info()
                .title("Search Service API")
                .description("Event Search Service powered by Elasticsearch with Debezium CDC - By Erez Cohen")
                .version("v1.0.0");
        return new OpenAPI().info(info);
    }
}
