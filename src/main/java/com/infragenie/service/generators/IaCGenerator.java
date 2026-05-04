package com.infragenie.service.generators;

import com.infragenie.model.ArchitectureBlueprint;

import java.util.Map;

/**
 * Strategy interface for IaC generators.
 * Each generator produces one type of output (Terraform, Dockerfile, K8s, etc.)
 */
public interface IaCGenerator {

    /**
     * The format this generator handles (e.g., "terraform", "dockerfile", "kubernetes")
     */
    String getFormat();

    /**
     * Generate IaC files from the blueprint.
     * @return Map of filename -> file content
     */
    Map<String, String> generate(ArchitectureBlueprint blueprint);
}

