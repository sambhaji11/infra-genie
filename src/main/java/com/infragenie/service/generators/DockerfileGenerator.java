package com.infragenie.service.generators;

import com.infragenie.exception.IaCGenerationException;
import com.infragenie.model.ArchitectureBlueprint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Generates Dockerfiles for each service in the blueprint.
 */
@Slf4j
@Component
public class DockerfileGenerator implements IaCGenerator {

    private final ChatClient chatClient;

    public DockerfileGenerator(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    public String getFormat() {
        return "dockerfile";
    }

    @Override
    public Map<String, String> generate(ArchitectureBlueprint blueprint) {
        log.info("Generating Dockerfiles for project: {}", blueprint.getProjectName());

        Map<String, String> files = new HashMap<>();

        for (ArchitectureBlueprint.ServiceComponent service : blueprint.getServices()) {
            String dockerfile = generateDockerfile(service, blueprint.getEnvironment());
            files.put("docker/" + service.getName() + "/Dockerfile", dockerfile);

            String dockerignore = generateDockerignore(service.getRuntime());
            files.put("docker/" + service.getName() + "/.dockerignore", dockerignore);
        }

        return files;
    }

    private String generateDockerfile(ArchitectureBlueprint.ServiceComponent service, String environment) {
        String prompt = String.format("""
                Generate a production-ready, multi-stage Dockerfile for a %s application.
                
                Service Details:
                - Name: %s
                - Type: %s
                - Runtime: %s
                - Port: %d
                - Environment: %s
                
                Requirements:
                - Use multi-stage build for minimal image size
                - Use specific version tags (not :latest)
                - Run as non-root user
                - Include HEALTHCHECK instruction
                - Add proper LABEL metadata (maintainer, version, description)
                - Optimize layer caching (copy dependency files first)
                - Use .dockerignore-friendly structure
                - Include security best practices (no secrets in image, minimal base image)
                - For Java: use Eclipse Temurin JDK for build, JRE for runtime
                - For Node: use Alpine-based images
                
                Return ONLY a valid Dockerfile, no markdown fences, no explanations.
                """,
                service.getRuntime(), service.getName(), service.getType(),
                service.getRuntime(), service.getPort(), environment);

        return callAI(prompt);
    }

    private String generateDockerignore(String runtime) {
        if (runtime.toLowerCase().contains("java")) {
            return """
                    .git
                    .gitignore
                    .idea
                    *.iml
                    target/
                    !target/*.jar
                    .mvn/
                    mvnw
                    mvnw.cmd
                    docker/
                    k8s/
                    docs/
                    *.md
                    .env
                    .env.*
                    """;
        } else if (runtime.toLowerCase().contains("node")) {
            return """
                    .git
                    .gitignore
                    node_modules/
                    npm-debug.log
                    .nyc_output
                    coverage/
                    .env
                    .env.*
                    docker/
                    k8s/
                    docs/
                    *.md
                    """;
        } else {
            return """
                    .git
                    .gitignore
                    .env
                    .env.*
                    docker/
                    k8s/
                    docs/
                    *.md
                    """;
        }
    }

    private String callAI(String prompt) {
        try {
            String response = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            String clean = response.strip();
            if (clean.startsWith("```")) {
                clean = clean.replaceAll("```(?:dockerfile)?\\s*", "").replaceAll("```\\s*$", "");
            }
            return clean.strip();
        } catch (Exception e) {
            log.error("AI call failed for Dockerfile generation", e);
            throw new IaCGenerationException("Failed to generate Dockerfile: " + e.getMessage(), e);
        }
    }
}
