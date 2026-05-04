package com.infragenie.service;

import com.infragenie.config.InfraGenieProperties;
import com.infragenie.exception.UnsupportedProviderException;
import com.infragenie.model.*;
import com.infragenie.service.generators.IaCGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

/**
 * Main orchestrator that coordinates the entire IaC generation pipeline:
 * 1. Validate the request
 * 2. Parse natural language → ArchitectureBlueprint (via AI)
 * 3. Generate IaC files using strategy-pattern generators
 * 4. Run security scan
 * 5. Generate architecture diagram & summary
 * 6. Return consolidated response
 */
@Slf4j
@Service
public class InfraGenieOrchestrator {

    private final InfraGenieProperties properties;
    private final BlueprintParserService blueprintParser;
    private final SecurityScannerService securityScanner;
    private final DiagramService diagramService;
    private final Map<String, IaCGenerator> generatorMap;

    public InfraGenieOrchestrator(InfraGenieProperties properties,
                                   BlueprintParserService blueprintParser,
                                   SecurityScannerService securityScanner,
                                   DiagramService diagramService,
                                   List<IaCGenerator> generators) {
        this.properties = properties;
        this.blueprintParser = blueprintParser;
        this.securityScanner = securityScanner;
        this.diagramService = diagramService;

        // Build a map of format -> generator for easy lookup
        this.generatorMap = new HashMap<>();
        for (IaCGenerator gen : generators) {
            this.generatorMap.put(gen.getFormat().toLowerCase(), gen);
        }
        log.info("Registered IaC generators: {}", generatorMap.keySet());
    }

    /**
     * Main entry point: takes a request, returns a complete IaC response.
     */
    public InfraResponse generate(InfraRequest request) {
        String requestId = UUID.randomUUID().toString();
        log.info("[{}] Starting IaC generation for provider: {}", requestId, request.getCloudProvider());

        // Step 1: Validate
        validateRequest(request);

        // Step 2: Parse description into structured blueprint
        log.info("[{}] Step 1/4: Parsing architecture description...", requestId);
        ArchitectureBlueprint blueprint = blueprintParser.parseDescription(request);
        log.info("[{}] Blueprint parsed: {} services, {} databases",
                requestId, blueprint.getServices().size(), blueprint.getDatabases().size());

        // Step 3: Determine output formats
        List<String> formats = resolveOutputFormats(request);
        log.info("[{}] Step 2/4: Generating IaC for formats: {}", requestId, formats);

        // Step 4: Generate IaC files
        Map<String, String> allFiles = new LinkedHashMap<>();
        for (String format : formats) {
            IaCGenerator generator = generatorMap.get(format.toLowerCase());
            if (generator != null) {
                log.info("[{}] Generating {}...", requestId, format);
                Map<String, String> files = generator.generate(blueprint);
                allFiles.putAll(files);
                log.info("[{}] {} generated {} files", requestId, format, files.size());
            } else {
                log.warn("[{}] No generator found for format: {}", requestId, format);
            }
        }

        // Step 5: Security scan
        log.info("[{}] Step 3/4: Running security scan...", requestId);
        List<SecurityFinding> findings = List.of();
        if (request.isEnableSecurityScan() && properties.getSecurity().isScanOnGenerate()) {
            findings = securityScanner.scan(blueprint, allFiles);
        }

        // Step 6: Generate diagram and summary
        log.info("[{}] Step 4/4: Generating architecture diagram & summary...", requestId);
        String diagram = diagramService.generateDiagram(blueprint);
        String summary = diagramService.generateSummary(blueprint);

        // Build response
        InfraResponse response = InfraResponse.builder()
                .requestId(requestId)
                .description(request.getDescription())
                .cloudProvider(request.getCloudProvider())
                .environment(request.getEnvironment())
                .generatedAt(Instant.now())
                .generatedFiles(allFiles)
                .architectureSummary(summary)
                .architectureDiagram(diagram)
                .securityFindings(findings)
                .build();

        log.info("[{}] Generation complete! {} files generated, {} security findings",
                requestId, allFiles.size(), findings.size());

        return response;
    }

    private void validateRequest(InfraRequest request) {
        String provider = request.getCloudProvider().toLowerCase();
        if (!properties.getSupportedProviders().contains(provider)) {
            throw new UnsupportedProviderException(
                    "Unsupported cloud provider: '" + provider + "'. Supported: " + properties.getSupportedProviders());
        }
    }

    private List<String> resolveOutputFormats(InfraRequest request) {
        if (request.getOutputFormats() != null && !request.getOutputFormats().isEmpty()) {
            return request.getOutputFormats();
        }
        // Default: generate all supported formats
        return properties.getSupportedOutputs();
    }
}

