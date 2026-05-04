package com.infragenie.service.generators;

import com.infragenie.exception.IaCGenerationException;
import com.infragenie.model.ArchitectureBlueprint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Generates Terraform (.tf) files from an ArchitectureBlueprint using AI.
 */
@Slf4j
@Component
public class TerraformGenerator implements IaCGenerator {

    private final ChatClient chatClient;

    public TerraformGenerator(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    public String getFormat() {
        return "terraform";
    }

    @Override
    public Map<String, String> generate(ArchitectureBlueprint blueprint) {
        log.info("Generating Terraform for provider: {}, project: {}",
                blueprint.getCloudProvider(), blueprint.getProjectName());

        Map<String, String> files = new HashMap<>();

        // Generate main.tf
        files.put("terraform/main.tf", generateMainTf(blueprint));
        // Generate variables.tf
        files.put("terraform/variables.tf", generateVariablesTf(blueprint));
        // Generate outputs.tf
        files.put("terraform/outputs.tf", generateOutputsTf(blueprint));
        // Generate provider.tf
        files.put("terraform/provider.tf", generateProviderTf(blueprint));

        return files;
    }

    private String generateMainTf(ArchitectureBlueprint blueprint) {
        String prompt = String.format("""
                Generate a Terraform main.tf file for the following architecture.
                Cloud Provider: %s
                Region: %s
                Environment: %s
                
                Services: %s
                Databases: %s
                Networking: %s
                Additional Resources: %s
                Tags: %s
                
                Requirements:
                - Use Terraform best practices (modules where appropriate)
                - Include proper resource naming with environment prefix
                - Add all specified tags to every resource
                - Use data sources where appropriate
                - Include comments explaining each resource block
                - Follow security best practices (encryption at rest, in transit, least privilege IAM)
                
                Return ONLY valid Terraform HCL code, no markdown fences, no explanations.
                """,
                blueprint.getCloudProvider(),
                blueprint.getRegion(),
                blueprint.getEnvironment(),
                blueprint.getServices(),
                blueprint.getDatabases(),
                blueprint.getNetworking(),
                blueprint.getAdditionalResources(),
                blueprint.getTags());

        return callAI(prompt);
    }

    private String generateVariablesTf(ArchitectureBlueprint blueprint) {
        String servicesInfo = blueprint.getServices().stream()
                .map(s -> s.getName() + " (port: " + s.getPort() + ", replicas: " + s.getReplicas() + ")")
                .collect(Collectors.joining(", "));

        String prompt = String.format("""
                Generate a Terraform variables.tf file for a %s %s deployment on %s.
                Services: %s
                Databases: %s
                
                Requirements:
                - Include variable for environment, region, project_name
                - Include variables for each service's replica count, CPU, memory
                - Include variables for database configurations
                - Add descriptions and sensible defaults for %s environment
                - Use proper Terraform variable types (string, number, map, list)
                
                Return ONLY valid Terraform HCL code, no markdown fences, no explanations.
                """,
                blueprint.getEnvironment(),
                blueprint.getProjectName(),
                blueprint.getCloudProvider(),
                servicesInfo,
                blueprint.getDatabases(),
                blueprint.getEnvironment());

        return callAI(prompt);
    }

    private String generateOutputsTf(ArchitectureBlueprint blueprint) {
        String prompt = String.format("""
                Generate a Terraform outputs.tf file for a %s deployment on %s.
                Services: %s
                Databases: %s
                
                Include outputs for:
                - Service endpoints / URLs
                - Database connection strings (marked as sensitive)
                - Load balancer DNS names
                - VPC/Network IDs
                
                Return ONLY valid Terraform HCL code, no markdown fences, no explanations.
                """,
                blueprint.getProjectName(),
                blueprint.getCloudProvider(),
                blueprint.getServices().stream().map(ArchitectureBlueprint.ServiceComponent::getName)
                        .collect(Collectors.joining(", ")),
                blueprint.getDatabases().stream().map(ArchitectureBlueprint.DatabaseComponent::getName)
                        .collect(Collectors.joining(", ")));

        return callAI(prompt);
    }

    private String generateProviderTf(ArchitectureBlueprint blueprint) {
        String providerBlock = switch (blueprint.getCloudProvider().toLowerCase()) {
            case "aws" -> String.format("""
                    terraform {
                      required_version = ">= 1.7.0"
                      required_providers {
                        aws = {
                          source  = "hashicorp/aws"
                          version = "~> 5.0"
                        }
                      }
                      backend "s3" {
                        bucket = "%s-terraform-state"
                        key    = "%s/terraform.tfstate"
                        region = "%s"
                      }
                    }
                    
                    provider "aws" {
                      region = var.region
                      default_tags {
                        tags = {
                          Environment = var.environment
                          Project     = "%s"
                          ManagedBy   = "infragenie-terraform"
                        }
                      }
                    }
                    """, blueprint.getProjectName(), blueprint.getEnvironment(),
                    blueprint.getRegion(), blueprint.getProjectName());

            case "azure" -> String.format("""
                    terraform {
                      required_version = ">= 1.7.0"
                      required_providers {
                        azurerm = {
                          source  = "hashicorp/azurerm"
                          version = "~> 3.0"
                        }
                      }
                    }
                    
                    provider "azurerm" {
                      features {}
                    }
                    """);

            case "gcp" -> String.format("""
                    terraform {
                      required_version = ">= 1.7.0"
                      required_providers {
                        google = {
                          source  = "hashicorp/google"
                          version = "~> 5.0"
                        }
                      }
                    }
                    
                    provider "google" {
                      project = var.project_id
                      region  = var.region
                    }
                    """);

            default -> "# Unsupported provider: " + blueprint.getCloudProvider();
        };

        return providerBlock;
    }

    private String callAI(String prompt) {
        try {
            String response = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            // Strip markdown fences if present
            String clean = response.strip();
            if (clean.startsWith("```")) {
                clean = clean.replaceAll("```(?:hcl|terraform)?\\s*", "").replaceAll("```\\s*$", "");
            }
            return clean.strip();
        } catch (Exception e) {
            log.error("AI call failed for Terraform generation", e);
            throw new IaCGenerationException("Failed to generate Terraform: " + e.getMessage(), e);
        }
    }
}
