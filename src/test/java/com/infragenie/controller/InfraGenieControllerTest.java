package com.infragenie.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infragenie.config.InfraGenieProperties;
import com.infragenie.model.InfraRequest;
import com.infragenie.model.InfraResponse;
import com.infragenie.service.InfraGenieOrchestrator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(InfraGenieController.class)
class InfraGenieControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private InfraGenieOrchestrator orchestrator;

    @MockitoBean
    private InfraGenieProperties properties;

    @Test
    void shouldGenerateIaC() throws Exception {
        InfraRequest request = InfraRequest.builder()
                .description("A Spring Boot microservice with PostgreSQL and Redis on AWS")
                .cloudProvider("aws")
                .environment("dev")
                .outputFormats(List.of("terraform", "dockerfile"))
                .enableSecurityScan(true)
                .build();

        InfraResponse response = InfraResponse.builder()
                .requestId("test-123")
                .description(request.getDescription())
                .cloudProvider("aws")
                .environment("dev")
                .generatedAt(Instant.now())
                .generatedFiles(Map.of(
                        "terraform/main.tf", "# terraform",
                        "docker/api/Dockerfile", "FROM eclipse-temurin:21"))
                .architectureSummary("Test summary")
                .architectureDiagram("graph TD\n  A-->B")
                .securityFindings(List.of())
                .build();

        when(orchestrator.generate(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestId").value("test-123"))
                .andExpect(jsonPath("$.cloudProvider").value("aws"))
                .andExpect(jsonPath("$.generatedFiles").isMap())
                .andExpect(jsonPath("$.architectureSummary").value("Test summary"));
    }

    @Test
    void shouldRejectInvalidRequest() throws Exception {
        InfraRequest request = InfraRequest.builder()
                .description("")  // Invalid: empty
                .cloudProvider("")  // Invalid: empty
                .build();

        mockMvc.perform(post("/api/v1/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isMap());
    }

    @Test
    void shouldReturnSupportedProviders() throws Exception {
        when(properties.getSupportedProviders()).thenReturn(List.of("aws", "azure", "gcp"));

        mockMvc.perform(get("/api/v1/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("aws"))
                .andExpect(jsonPath("$[1]").value("azure"))
                .andExpect(jsonPath("$[2]").value("gcp"));
    }

    @Test
    void shouldReturnSupportedFormats() throws Exception {
        when(properties.getSupportedOutputs()).thenReturn(List.of("terraform", "dockerfile", "kubernetes"));

        mockMvc.perform(get("/api/v1/formats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("terraform"));
    }

    @Test
    void shouldReturnHealthCheck() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("InfraGenie"));
    }
}

