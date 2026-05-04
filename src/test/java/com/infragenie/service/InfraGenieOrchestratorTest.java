package com.infragenie.service;

import com.infragenie.config.InfraGenieProperties;
import com.infragenie.exception.UnsupportedProviderException;
import com.infragenie.model.*;
import com.infragenie.service.generators.IaCGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InfraGenieOrchestratorTest {

    @Mock
    private BlueprintParserService blueprintParser;

    @Mock
    private SecurityScannerService securityScanner;

    @Mock
    private DiagramService diagramService;

    @Mock
    private IaCGenerator terraformGenerator;

    @Mock
    private IaCGenerator dockerfileGenerator;

    private InfraGenieProperties properties;
    private InfraGenieOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        properties = new InfraGenieProperties();
        properties.setSupportedProviders(List.of("aws", "azure", "gcp"));
        properties.setSupportedOutputs(List.of("terraform", "dockerfile", "kubernetes"));

        when(terraformGenerator.getFormat()).thenReturn("terraform");
        when(dockerfileGenerator.getFormat()).thenReturn("dockerfile");

        orchestrator = new InfraGenieOrchestrator(
                properties, blueprintParser, securityScanner, diagramService,
                List.of(terraformGenerator, dockerfileGenerator));
    }

    @Test
    void shouldGenerateIaCSuccessfully() {
        // Given
        InfraRequest request = InfraRequest.builder()
                .description("A Spring Boot API with PostgreSQL on AWS")
                .cloudProvider("aws")
                .environment("dev")
                .outputFormats(List.of("terraform"))
                .enableSecurityScan(false)
                .build();

        ArchitectureBlueprint blueprint = ArchitectureBlueprint.builder()
                .projectName("my-api")
                .cloudProvider("aws")
                .environment("dev")
                .region("us-east-1")
                .services(List.of(
                        ArchitectureBlueprint.ServiceComponent.builder()
                                .name("api")
                                .type("api")
                                .runtime("java-21")
                                .replicas(1)
                                .cpuRequest("250m")
                                .memoryRequest("256Mi")
                                .port(8080)
                                .publicFacing(true)
                                .build()))
                .databases(List.of(
                        ArchitectureBlueprint.DatabaseComponent.builder()
                                .name("main-db")
                                .engine("postgresql")
                                .version("16")
                                .tier("small")
                                .highAvailability(false)
                                .build()))
                .networking(List.of())
                .additionalResources(List.of())
                .tags(Map.of("environment", "dev"))
                .build();

        when(blueprintParser.parseDescription(any())).thenReturn(blueprint);
        when(terraformGenerator.generate(any())).thenReturn(Map.of("terraform/main.tf", "# terraform code"));
        when(diagramService.generateDiagram(any())).thenReturn("graph TD\n  A-->B");
        when(diagramService.generateSummary(any())).thenReturn("Architecture summary");

        // When
        InfraResponse response = orchestrator.generate(request);

        // Then
        assertNotNull(response);
        assertNotNull(response.getRequestId());
        assertEquals("aws", response.getCloudProvider());
        assertEquals("dev", response.getEnvironment());
        assertFalse(response.getGeneratedFiles().isEmpty());
        assertTrue(response.getGeneratedFiles().containsKey("terraform/main.tf"));
        assertEquals("Architecture summary", response.getArchitectureSummary());
        assertNotNull(response.getArchitectureDiagram());

        verify(blueprintParser).parseDescription(any());
        verify(terraformGenerator).generate(any());
        verify(securityScanner, never()).scan(any(), any());
    }

    @Test
    void shouldRejectUnsupportedProvider() {
        InfraRequest request = InfraRequest.builder()
                .description("Some architecture")
                .cloudProvider("unsupported-cloud")
                .environment("dev")
                .build();

        assertThrows(UnsupportedProviderException.class, () -> orchestrator.generate(request));
    }

    @Test
    void shouldRunSecurityScanWhenEnabled() {
        InfraRequest request = InfraRequest.builder()
                .description("A web app on AWS")
                .cloudProvider("aws")
                .environment("production")
                .outputFormats(List.of("terraform"))
                .enableSecurityScan(true)
                .build();

        ArchitectureBlueprint blueprint = ArchitectureBlueprint.builder()
                .projectName("web-app")
                .cloudProvider("aws")
                .environment("production")
                .region("us-east-1")
                .services(List.of())
                .databases(List.of())
                .networking(List.of())
                .additionalResources(List.of())
                .tags(Map.of())
                .build();

        when(blueprintParser.parseDescription(any())).thenReturn(blueprint);
        when(terraformGenerator.generate(any())).thenReturn(Map.of("terraform/main.tf", "# code"));
        when(securityScanner.scan(any(), any())).thenReturn(List.of(
                SecurityFinding.builder()
                        .severity(SecurityFinding.Severity.HIGH)
                        .resource("main.tf")
                        .finding("Test finding")
                        .recommendation("Fix it")
                        .build()));
        when(diagramService.generateDiagram(any())).thenReturn("graph TD");
        when(diagramService.generateSummary(any())).thenReturn("Summary");

        InfraResponse response = orchestrator.generate(request);

        assertNotNull(response.getSecurityFindings());
        assertEquals(1, response.getSecurityFindings().size());
        assertEquals(SecurityFinding.Severity.HIGH, response.getSecurityFindings().get(0).getSeverity());

        verify(securityScanner).scan(any(), any());
    }

    @Test
    void shouldDefaultToAllFormatsWhenNoneSpecified() {
        InfraRequest request = InfraRequest.builder()
                .description("A web app on Azure")
                .cloudProvider("azure")
                .environment("dev")
                .outputFormats(null)
                .enableSecurityScan(false)
                .build();

        ArchitectureBlueprint blueprint = ArchitectureBlueprint.builder()
                .projectName("web-app")
                .cloudProvider("azure")
                .environment("dev")
                .region("eastus")
                .services(List.of())
                .databases(List.of())
                .networking(List.of())
                .additionalResources(List.of())
                .tags(Map.of())
                .build();

        when(blueprintParser.parseDescription(any())).thenReturn(blueprint);
        when(terraformGenerator.generate(any())).thenReturn(Map.of("main.tf", "# code"));
        when(dockerfileGenerator.generate(any())).thenReturn(Map.of("Dockerfile", "FROM alpine"));
        when(diagramService.generateDiagram(any())).thenReturn("graph TD");
        when(diagramService.generateSummary(any())).thenReturn("Summary");

        InfraResponse response = orchestrator.generate(request);

        // Should have called both available generators (terraform + dockerfile)
        verify(terraformGenerator).generate(any());
        verify(dockerfileGenerator).generate(any());
    }
}

