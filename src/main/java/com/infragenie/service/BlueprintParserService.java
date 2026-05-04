package com.infragenie.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infragenie.exception.IaCGenerationException;
import com.infragenie.model.ArchitectureBlueprint;
import com.infragenie.model.InfraRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * Uses Gen AI to parse a natural language architecture description
 * into a structured ArchitectureBlueprint.
 */
@Slf4j
@Service
public class BlueprintParserService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    public BlueprintParserService(ChatClient.Builder chatClientBuilder, ObjectMapper objectMapper) {
        this.chatClient = chatClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    /**
     * Parse a natural language description into a structured ArchitectureBlueprint.
     */
    public ArchitectureBlueprint parseDescription(InfraRequest request) {
        log.info("Parsing architecture description for provider: {}", request.getCloudProvider());

        String systemPrompt = """
                You are an expert cloud architect. Your job is to parse a natural language description
                of a software architecture into a structured JSON blueprint.
                
                Rules:
                - Identify all services, databases, and networking components
                - Assign sensible defaults for CPU, memory, replicas based on the environment
                - For "dev" environment: use minimal resources (1 replica, 256Mi memory, 250m CPU)
                - For "staging": moderate resources (2 replicas, 512Mi memory, 500m CPU)
                - For "production": production-grade (3+ replicas, 1Gi memory, 1000m CPU, HA enabled)
                - Always include proper tagging with environment, project name, and managed-by=infragenie
                - Infer the best cloud region if not specified
                
                Return ONLY valid JSON matching this schema (no markdown, no explanation):
                {
                  "projectName": "string",
                  "cloudProvider": "string",
                  "environment": "string",
                  "region": "string",
                  "services": [{
                    "name": "string",
                    "type": "web-app|api|worker|cron",
                    "runtime": "string",
                    "replicas": number,
                    "cpuRequest": "string",
                    "memoryRequest": "string",
                    "port": number,
                    "publicFacing": boolean,
                    "envVars": {"key": "value"}
                  }],
                  "databases": [{
                    "name": "string",
                    "engine": "postgresql|mysql|redis|mongodb",
                    "version": "string",
                    "tier": "small|medium|large",
                    "highAvailability": boolean
                  }],
                  "networking": [{
                    "name": "string",
                    "type": "vpc|subnet|load-balancer|cdn|dns",
                    "properties": {"key": "value"}
                  }],
                  "additionalResources": ["string"],
                  "tags": {"key": "value"}
                }
                """;

        String userPrompt = String.format("""
                Cloud Provider: %s
                Environment: %s
                
                Architecture Description:
                %s
                """, request.getCloudProvider(), request.getEnvironment(), request.getDescription());

        try {
            String response = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .content();

            log.debug("AI Blueprint response: {}", response);

            // Clean up response — strip markdown fences if present
            String json = response.strip();
            if (json.startsWith("```")) {
                json = json.replaceAll("```json\\s*", "").replaceAll("```\\s*", "");
            }

            return objectMapper.readValue(json, ArchitectureBlueprint.class);

        } catch (Exception e) {
            log.error("Failed to parse architecture description", e);
            throw new IaCGenerationException("Failed to parse architecture description: " + e.getMessage(), e);
        }
    }
}
