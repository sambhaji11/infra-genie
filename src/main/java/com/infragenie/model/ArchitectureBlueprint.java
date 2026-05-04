package com.infragenie.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Intermediate representation of the parsed architecture
 * produced by AI before generating specific IaC outputs.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArchitectureBlueprint {

    private String projectName;
    private String cloudProvider;
    private String environment;
    private String region;

    private List<ServiceComponent> services;
    private List<DatabaseComponent> databases;
    private List<NetworkComponent> networking;
    private List<String> additionalResources;

    private Map<String, String> tags;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ServiceComponent {
        private String name;
        private String type;          // e.g., "web-app", "api", "worker", "cron"
        private String runtime;       // e.g., "java-21", "node-20", "python-3.12"
        private int replicas;
        private String cpuRequest;
        private String memoryRequest;
        private int port;
        private boolean publicFacing;
        private Map<String, String> envVars;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DatabaseComponent {
        private String name;
        private String engine;        // e.g., "postgresql", "mysql", "redis", "mongodb"
        private String version;
        private String tier;          // e.g., "small", "medium", "large"
        private boolean highAvailability;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NetworkComponent {
        private String name;
        private String type;          // e.g., "vpc", "subnet", "load-balancer", "cdn"
        private Map<String, String> properties;
    }
}

