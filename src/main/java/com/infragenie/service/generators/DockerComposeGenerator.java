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
 * Generates docker-compose.yml for local development / testing.
 */
@Slf4j
@Component
public class DockerComposeGenerator implements IaCGenerator {

    private final ChatClient chatClient;

    public DockerComposeGenerator(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    public String getFormat() {
        return "docker-compose";
    }

    @Override
    public Map<String, String> generate(ArchitectureBlueprint blueprint) {
        log.info("Generating docker-compose.yml for project: {}", blueprint.getProjectName());

        Map<String, String> files = new HashMap<>();
        files.put("docker-compose.yml", generateComposeFile(blueprint));
        files.put(".env.example", generateEnvExample(blueprint));
        return files;
    }

    private String generateComposeFile(ArchitectureBlueprint blueprint) {
        String prompt = String.format("""
                Generate a production-quality docker-compose.yml for local development with these components:
                
                Project: %s
                
                Services:
                %s
                
                Databases:
                %s
                
                Requirements:
                - Use Docker Compose v3.8+ syntax
                - Include health checks for all services
                - Include proper networking (create a custom bridge network)
                - Include volume mounts for database persistence
                - Include resource limits (deploy.resources)
                - Include restart policies
                - Include depends_on with condition: service_healthy
                - Use environment variables from .env file
                - Include a reverse proxy (nginx/traefik) if there are public-facing services
                - Add comments explaining the configuration
                
                Return ONLY valid docker-compose YAML, no markdown fences, no explanations.
                """,
                blueprint.getProjectName(),
                blueprint.getServices().stream()
                        .map(s -> String.format("  - %s (runtime: %s, port: %d, public: %s, env: %s)",
                                s.getName(), s.getRuntime(), s.getPort(), s.isPublicFacing(), s.getEnvVars()))
                        .collect(Collectors.joining("\n")),
                blueprint.getDatabases().stream()
                        .map(d -> String.format("  - %s (engine: %s, version: %s)",
                                d.getName(), d.getEngine(), d.getVersion()))
                        .collect(Collectors.joining("\n")));

        return callAI(prompt);
    }

    private String generateEnvExample(ArchitectureBlueprint blueprint) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(blueprint.getProjectName()).append(" - Environment Variables\n");
        sb.append("# Copy this file to .env and fill in the values\n\n");
        sb.append("# General\n");
        sb.append("ENVIRONMENT=").append(blueprint.getEnvironment()).append("\n");
        sb.append("PROJECT_NAME=").append(blueprint.getProjectName()).append("\n\n");

        for (ArchitectureBlueprint.DatabaseComponent db : blueprint.getDatabases()) {
            sb.append("# ").append(db.getName()).append(" (").append(db.getEngine()).append(")\n");
            String prefix = db.getName().toUpperCase().replace("-", "_");
            sb.append(prefix).append("_HOST=localhost\n");
            sb.append(prefix).append("_PORT=").append(getDefaultPort(db.getEngine())).append("\n");
            sb.append(prefix).append("_USER=admin\n");
            sb.append(prefix).append("_PASSWORD=changeme\n");
            sb.append(prefix).append("_DATABASE=").append(blueprint.getProjectName().replace("-", "_")).append("\n\n");
        }

        for (ArchitectureBlueprint.ServiceComponent svc : blueprint.getServices()) {
            if (svc.getEnvVars() != null) {
                sb.append("# ").append(svc.getName()).append("\n");
                svc.getEnvVars().forEach((k, v) ->
                        sb.append(k).append("=").append(v).append("\n"));
                sb.append("\n");
            }
        }

        return sb.toString();
    }

    private String getDefaultPort(String engine) {
        return switch (engine.toLowerCase()) {
            case "postgresql", "postgres" -> "5432";
            case "mysql", "mariadb" -> "3306";
            case "mongodb", "mongo" -> "27017";
            case "redis" -> "6379";
            default -> "3306";
        };
    }

    private String callAI(String prompt) {
        try {
            String response = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            String clean = response.strip();
            if (clean.startsWith("```")) {
                clean = clean.replaceAll("```(?:yaml|yml)?\\s*", "").replaceAll("```\\s*$", "");
            }
            return clean.strip();
        } catch (Exception e) {
            log.error("AI call failed for Docker Compose generation", e);
            throw new IaCGenerationException("Failed to generate Docker Compose: " + e.getMessage(), e);
        }
    }
}
