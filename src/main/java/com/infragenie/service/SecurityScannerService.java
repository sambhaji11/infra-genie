package com.infragenie.service;

import com.infragenie.model.ArchitectureBlueprint;
import com.infragenie.model.SecurityFinding;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Scans generated IaC files for security issues and provides recommendations.
 */
@Slf4j
@Service
public class SecurityScannerService {

    private final ChatClient chatClient;

    public SecurityScannerService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    /**
     * Perform static analysis on blueprint and generated files for security issues.
     */
    public List<SecurityFinding> scan(ArchitectureBlueprint blueprint, Map<String, String> generatedFiles) {
        log.info("Running security scan on generated IaC...");

        List<SecurityFinding> findings = new ArrayList<>();

        // Rule-based checks
        findings.addAll(checkBlueprintSecurity(blueprint));

        // AI-powered deep scan on generated files
        findings.addAll(aiSecurityScan(generatedFiles));

        log.info("Security scan complete: {} findings", findings.size());
        return findings;
    }

    private List<SecurityFinding> checkBlueprintSecurity(ArchitectureBlueprint blueprint) {
        List<SecurityFinding> findings = new ArrayList<>();

        // Check: databases should have HA enabled in production
        if ("production".equalsIgnoreCase(blueprint.getEnvironment())) {
            for (ArchitectureBlueprint.DatabaseComponent db : blueprint.getDatabases()) {
                if (!db.isHighAvailability()) {
                    findings.add(SecurityFinding.builder()
                            .severity(SecurityFinding.Severity.HIGH)
                            .resource(db.getName())
                            .finding("Database '" + db.getName() + "' does not have High Availability enabled in production")
                            .recommendation("Enable HA for production databases to ensure uptime SLA")
                            .build());
                }
            }

            // Check: minimum replicas in production
            for (ArchitectureBlueprint.ServiceComponent svc : blueprint.getServices()) {
                if (svc.getReplicas() < 2) {
                    findings.add(SecurityFinding.builder()
                            .severity(SecurityFinding.Severity.MEDIUM)
                            .resource(svc.getName())
                            .finding("Service '" + svc.getName() + "' has only " + svc.getReplicas() + " replica(s) in production")
                            .recommendation("Use at least 2 replicas in production for high availability")
                            .build());
                }
            }
        }

        // Check: public-facing services should not expose internal ports
        for (ArchitectureBlueprint.ServiceComponent svc : blueprint.getServices()) {
            if (svc.isPublicFacing() && "worker".equals(svc.getType())) {
                findings.add(SecurityFinding.builder()
                        .severity(SecurityFinding.Severity.HIGH)
                        .resource(svc.getName())
                        .finding("Worker service '" + svc.getName() + "' is marked as public-facing")
                        .recommendation("Worker services should not be public-facing. Remove public access.")
                        .build());
            }
        }

        return findings;
    }

    private List<SecurityFinding> aiSecurityScan(Map<String, String> generatedFiles) {
        List<SecurityFinding> findings = new ArrayList<>();

        // Only scan a subset of key files to conserve AI tokens
        for (Map.Entry<String, String> entry : generatedFiles.entrySet()) {
            String filename = entry.getKey();
            if (filename.endsWith(".tf") || filename.contains("deployment") || filename.equals("docker-compose.yml")) {
                try {
                    List<SecurityFinding> fileFindings = scanFile(filename, entry.getValue());
                    findings.addAll(fileFindings);
                } catch (Exception e) {
                    log.warn("AI security scan failed for {}: {}", filename, e.getMessage());
                }
            }
        }

        return findings;
    }

    private List<SecurityFinding> scanFile(String filename, String content) {
        String prompt = String.format("""
                You are a cloud security expert. Analyze this IaC file for security issues.
                
                File: %s
                Content:
                ```
                %s
                ```
                
                Check for:
                - Hardcoded secrets or credentials
                - Overly permissive IAM/RBAC policies
                - Missing encryption (at rest, in transit)
                - Public exposure of internal services
                - Missing resource limits
                - Missing network policies
                - Using :latest tags
                - Running as root
                - Missing health checks
                
                Return findings as JSON array (empty array if no issues):
                [{"severity": "LOW|MEDIUM|HIGH|CRITICAL", "resource": "resource name", "finding": "description", "recommendation": "fix"}]
                
                Return ONLY valid JSON, no markdown fences, no explanations.
                """, filename, content.length() > 3000 ? content.substring(0, 3000) + "\n... (truncated)" : content);

        try {
            String response = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            String json = response.strip();
            if (json.startsWith("```")) {
                json = json.replaceAll("```json\\s*", "").replaceAll("```\\s*", "");
            }

            // Parse the JSON array manually to handle AI response variations
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(json);

            List<SecurityFinding> results = new ArrayList<>();
            if (node.isArray()) {
                for (com.fasterxml.jackson.databind.JsonNode item : node) {
                    results.add(SecurityFinding.builder()
                            .severity(SecurityFinding.Severity.valueOf(
                                    item.get("severity").asText().toUpperCase()))
                            .resource(item.has("resource") ? item.get("resource").asText() : filename)
                            .finding(item.get("finding").asText())
                            .recommendation(item.get("recommendation").asText())
                            .build());
                }
            }
            return results;
        } catch (Exception e) {
            log.warn("Failed to parse AI security findings for {}: {}", filename, e.getMessage());
            return List.of();
        }
    }
}
