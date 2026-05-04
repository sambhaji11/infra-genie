package com.infragenie.service;

import com.infragenie.model.ArchitectureBlueprint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * Generates architecture diagrams (Mermaid format) and summaries from blueprints.
 */
@Slf4j
@Service
public class DiagramService {

    private final ChatClient chatClient;

    public DiagramService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    /**
     * Generate a Mermaid architecture diagram from the blueprint.
     */
    public String generateDiagram(ArchitectureBlueprint blueprint) {
        log.info("Generating architecture diagram for: {}", blueprint.getProjectName());

        String prompt = String.format("""
                Generate a Mermaid.js architecture diagram for this cloud infrastructure:
                
                Project: %s
                Provider: %s
                Environment: %s
                
                Services: %s
                Databases: %s
                Networking: %s
                
                Requirements:
                - Use Mermaid "graph TD" (top-down) syntax
                - Show all services, databases, and their connections
                - Include a load balancer / ingress for public-facing services
                - Show the cloud provider boundary
                - Use appropriate shapes (rounded for services, cylinder for databases, etc.)
                - Use colors/styles for different component types
                - Include the internet/user as entry point
                
                Return ONLY valid Mermaid code, no markdown fences, no explanations.
                """,
                blueprint.getProjectName(),
                blueprint.getCloudProvider(),
                blueprint.getEnvironment(),
                blueprint.getServices(),
                blueprint.getDatabases(),
                blueprint.getNetworking());

        try {
            String response = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            String clean = response.strip();
            if (clean.startsWith("```")) {
                clean = clean.replaceAll("```(?:mermaid)?\\s*", "").replaceAll("```\\s*$", "");
            }
            return clean.strip();
        } catch (Exception e) {
            log.warn("Failed to generate architecture diagram: {}", e.getMessage());
            return "graph TD\n    A[InfraGenie] --> B[Diagram generation failed]";
        }
    }

    /**
     * Generate a human-readable architecture summary.
     */
    public String generateSummary(ArchitectureBlueprint blueprint) {
        log.info("Generating architecture summary for: {}", blueprint.getProjectName());

        String prompt = String.format("""
                Write a concise architecture summary (3-5 paragraphs) for this cloud infrastructure:
                
                Project: %s
                Provider: %s
                Environment: %s
                Region: %s
                
                Services: %s
                Databases: %s
                Networking: %s
                Additional: %s
                
                Include:
                - Overview of what the architecture achieves
                - Key design decisions and trade-offs
                - Security measures in place
                - Scalability characteristics
                - Estimated resource usage
                
                Write in a professional technical style, suitable for an architecture document.
                """,
                blueprint.getProjectName(),
                blueprint.getCloudProvider(),
                blueprint.getEnvironment(),
                blueprint.getRegion(),
                blueprint.getServices(),
                blueprint.getDatabases(),
                blueprint.getNetworking(),
                blueprint.getAdditionalResources());

        try {
            return chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();
        } catch (Exception e) {
            log.warn("Failed to generate architecture summary: {}", e.getMessage());
            return "Architecture summary generation failed. Please review the generated files manually.";
        }
    }
}
