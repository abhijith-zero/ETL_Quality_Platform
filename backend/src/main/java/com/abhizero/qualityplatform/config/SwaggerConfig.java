package com.abhizero.qualityplatform.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Quality Platform API")
                        .description("REST API for the ETL data validation platform. " +
                                "Manages data sources, test suites, rules, and validation executions.")
                        .version("v1"))
                .tags(List.of(
                        new Tag().name("Data Sources").description("Register and manage external database connections"),
                        new Tag().name("Test Suites").description("Create and manage logical groupings of test rules"),
                        new Tag().name("Test Rules").description("Define validation rules within a suite"),
                        new Tag().name("Validation").description("Trigger suite executions and poll results")
                ));
    }
}
