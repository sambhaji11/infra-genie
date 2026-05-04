package com.infragenie.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI infraGenieOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("InfraGenie API")
                        .description("AI-powered Cloud-Native Infrastructure-as-Code Generator. " +
                                "Describe your architecture in plain English and get production-ready " +
                                "Terraform, Dockerfiles, Kubernetes manifests, Helm charts, and more.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("InfraGenie Team")
                                .url("https://github.com/infragenie"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")));
    }
}

