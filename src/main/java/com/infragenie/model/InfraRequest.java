package com.infragenie.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request payload for generating IaC from a natural language description.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InfraRequest {

    @NotBlank(message = "Description is required")
    @Size(min = 10, max = 5000, message = "Description must be between 10 and 5000 characters")
    private String description;

    /**
     * Target cloud provider: aws, azure, gcp
     */
    @NotBlank(message = "Cloud provider is required")
    private String cloudProvider;

    /**
     * Desired output formats: terraform, dockerfile, kubernetes, helm, docker-compose
     */
    private List<String> outputFormats;

    /**
     * Optional: environment (dev, staging, production)
     */
    @Builder.Default
    private String environment = "dev";

    /**
     * Optional: enable security best practices scanning
     */
    @Builder.Default
    private boolean enableSecurityScan = true;
}

