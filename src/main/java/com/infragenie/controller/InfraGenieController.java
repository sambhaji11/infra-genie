package com.infragenie.controller;

import com.infragenie.config.InfraGenieProperties;
import com.infragenie.model.InfraRequest;
import com.infragenie.model.InfraResponse;
import com.infragenie.service.InfraGenieOrchestrator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "InfraGenie", description = "AI-powered Infrastructure-as-Code Generator")
public class InfraGenieController {

    private final InfraGenieOrchestrator orchestrator;
    private final InfraGenieProperties properties;

    @PostMapping("/generate")
    @Operation(
            summary = "Generate IaC from natural language",
            description = "Describe your architecture in plain English and get production-ready " +
                    "Terraform, Dockerfiles, Kubernetes manifests, Helm charts, and docker-compose files."
    )
    public ResponseEntity<InfraResponse> generate(@Valid @RequestBody InfraRequest request) {
        log.info("Received generation request: provider={}, formats={}, env={}",
                request.getCloudProvider(), request.getOutputFormats(), request.getEnvironment());

        InfraResponse response = orchestrator.generate(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/providers")
    @Operation(summary = "List supported cloud providers")
    public ResponseEntity<List<String>> getSupportedProviders() {
        return ResponseEntity.ok(properties.getSupportedProviders());
    }

    @GetMapping("/formats")
    @Operation(summary = "List supported output formats")
    public ResponseEntity<List<String>> getSupportedFormats() {
        return ResponseEntity.ok(properties.getSupportedOutputs());
    }

    @GetMapping("/health")
    @Operation(summary = "Health check")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "InfraGenie",
                "version", "1.0.0"
        ));
    }
}

