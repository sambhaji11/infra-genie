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
 * Generates Kubernetes manifests (Deployments, Services, Ingress, ConfigMaps, etc.)
 */
@Slf4j
@Component
public class KubernetesGenerator implements IaCGenerator {

    private final ChatClient chatClient;

    public KubernetesGenerator(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    public String getFormat() {
        return "kubernetes";
    }

    @Override
    public Map<String, String> generate(ArchitectureBlueprint blueprint) {
        log.info("Generating Kubernetes manifests for project: {}", blueprint.getProjectName());

        Map<String, String> files = new HashMap<>();

        // Namespace
        files.put("k8s/namespace.yaml", generateNamespace(blueprint));

        // Per-service manifests
        for (ArchitectureBlueprint.ServiceComponent service : blueprint.getServices()) {
            String deploymentAndService = generateDeploymentAndService(service, blueprint);
            files.put("k8s/" + service.getName() + "-deployment.yaml", deploymentAndService);
        }

        // Ingress
        if (blueprint.getServices().stream().anyMatch(ArchitectureBlueprint.ServiceComponent::isPublicFacing)) {
            files.put("k8s/ingress.yaml", generateIngress(blueprint));
        }

        // ConfigMap for shared configuration
        files.put("k8s/configmap.yaml", generateConfigMap(blueprint));

        // Network Policies
        files.put("k8s/network-policy.yaml", generateNetworkPolicy(blueprint));

        // HPA (Horizontal Pod Autoscaler) for production
        if ("production".equalsIgnoreCase(blueprint.getEnvironment())) {
            files.put("k8s/hpa.yaml", generateHPA(blueprint));
        }

        return files;
    }

    private String generateNamespace(ArchitectureBlueprint blueprint) {
        return String.format("""
                apiVersion: v1
                kind: Namespace
                metadata:
                  name: %s-%s
                  labels:
                    app.kubernetes.io/managed-by: infragenie
                    environment: %s
                """, blueprint.getProjectName(), blueprint.getEnvironment(), blueprint.getEnvironment());
    }

    private String generateDeploymentAndService(ArchitectureBlueprint.ServiceComponent service,
                                                 ArchitectureBlueprint blueprint) {
        String namespace = blueprint.getProjectName() + "-" + blueprint.getEnvironment();

        String envVarsYaml = "";
        if (service.getEnvVars() != null && !service.getEnvVars().isEmpty()) {
            envVarsYaml = service.getEnvVars().entrySet().stream()
                    .map(e -> String.format("            - name: %s\n              value: \"%s\"", e.getKey(), e.getValue()))
                    .collect(Collectors.joining("\n"));
        }

        return String.format("""
                apiVersion: apps/v1
                kind: Deployment
                metadata:
                  name: %s
                  namespace: %s
                  labels:
                    app: %s
                    app.kubernetes.io/name: %s
                    app.kubernetes.io/part-of: %s
                    app.kubernetes.io/managed-by: infragenie
                    environment: %s
                spec:
                  replicas: %d
                  selector:
                    matchLabels:
                      app: %s
                  template:
                    metadata:
                      labels:
                        app: %s
                        environment: %s
                    spec:
                      securityContext:
                        runAsNonRoot: true
                        runAsUser: 1000
                        fsGroup: 2000
                      containers:
                        - name: %s
                          image: %s/%s:latest
                          ports:
                            - containerPort: %d
                              protocol: TCP
                          resources:
                            requests:
                              cpu: "%s"
                              memory: "%s"
                            limits:
                              cpu: "%s"
                              memory: "%s"
                          livenessProbe:
                            httpGet:
                              path: /actuator/health
                              port: %d
                            initialDelaySeconds: 30
                            periodSeconds: 10
                          readinessProbe:
                            httpGet:
                              path: /actuator/health/readiness
                              port: %d
                            initialDelaySeconds: 15
                            periodSeconds: 5
                          env:
                            - name: SPRING_PROFILES_ACTIVE
                              value: "%s"
                %s
                ---
                apiVersion: v1
                kind: Service
                metadata:
                  name: %s-svc
                  namespace: %s
                  labels:
                    app: %s
                spec:
                  type: %s
                  selector:
                    app: %s
                  ports:
                    - port: %d
                      targetPort: %d
                      protocol: TCP
                """,
                service.getName(), namespace,
                service.getName(), service.getName(), blueprint.getProjectName(), blueprint.getEnvironment(),
                service.getReplicas(),
                service.getName(),
                service.getName(), blueprint.getEnvironment(),
                service.getName(),
                blueprint.getProjectName(), service.getName(),
                service.getPort(),
                service.getCpuRequest(), service.getMemoryRequest(),
                doubleCpu(service.getCpuRequest()), doubleMemory(service.getMemoryRequest()),
                service.getPort(), service.getPort(),
                blueprint.getEnvironment(),
                envVarsYaml,
                service.getName(), namespace, service.getName(),
                service.isPublicFacing() ? "LoadBalancer" : "ClusterIP",
                service.getName(),
                service.getPort(), service.getPort());
    }

    private String generateIngress(ArchitectureBlueprint blueprint) {
        String prompt = String.format("""
                Generate a Kubernetes Ingress YAML manifest for project "%s" in namespace "%s-%s".
                
                Public-facing services:
                %s
                
                Requirements:
                - Use networking.k8s.io/v1 API
                - Include TLS configuration placeholder
                - Include nginx ingress annotations for rate limiting and SSL redirect
                - Use proper path-based routing
                
                Return ONLY valid YAML, no markdown fences, no explanations.
                """,
                blueprint.getProjectName(),
                blueprint.getProjectName(), blueprint.getEnvironment(),
                blueprint.getServices().stream()
                        .filter(ArchitectureBlueprint.ServiceComponent::isPublicFacing)
                        .map(s -> "- " + s.getName() + " (port: " + s.getPort() + ")")
                        .collect(Collectors.joining("\n")));

        return callAI(prompt);
    }

    private String generateConfigMap(ArchitectureBlueprint blueprint) {
        String namespace = blueprint.getProjectName() + "-" + blueprint.getEnvironment();
        return String.format("""
                apiVersion: v1
                kind: ConfigMap
                metadata:
                  name: %s-config
                  namespace: %s
                  labels:
                    app.kubernetes.io/part-of: %s
                    app.kubernetes.io/managed-by: infragenie
                data:
                  ENVIRONMENT: "%s"
                  CLOUD_PROVIDER: "%s"
                  REGION: "%s"
                  LOG_LEVEL: "%s"
                """,
                blueprint.getProjectName(), namespace, blueprint.getProjectName(),
                blueprint.getEnvironment(), blueprint.getCloudProvider(), blueprint.getRegion(),
                "production".equalsIgnoreCase(blueprint.getEnvironment()) ? "INFO" : "DEBUG");
    }

    private String generateNetworkPolicy(ArchitectureBlueprint blueprint) {
        String namespace = blueprint.getProjectName() + "-" + blueprint.getEnvironment();
        return String.format("""
                apiVersion: networking.k8s.io/v1
                kind: NetworkPolicy
                metadata:
                  name: %s-default-deny
                  namespace: %s
                spec:
                  podSelector: {}
                  policyTypes:
                    - Ingress
                    - Egress
                  ingress:
                    - from:
                        - namespaceSelector:
                            matchLabels:
                              name: %s
                  egress:
                    - to:
                        - namespaceSelector:
                            matchLabels:
                              name: %s
                    - to:
                        - namespaceSelector: {}
                      ports:
                        - port: 53
                          protocol: UDP
                        - port: 53
                          protocol: TCP
                """, blueprint.getProjectName(), namespace, namespace, namespace);
    }

    private String generateHPA(ArchitectureBlueprint blueprint) {
        String namespace = blueprint.getProjectName() + "-" + blueprint.getEnvironment();
        StringBuilder sb = new StringBuilder();
        for (ArchitectureBlueprint.ServiceComponent service : blueprint.getServices()) {
            if (!sb.isEmpty()) sb.append("\n---\n");
            sb.append(String.format("""
                    apiVersion: autoscaling/v2
                    kind: HorizontalPodAutoscaler
                    metadata:
                      name: %s-hpa
                      namespace: %s
                    spec:
                      scaleTargetRef:
                        apiVersion: apps/v1
                        kind: Deployment
                        name: %s
                      minReplicas: %d
                      maxReplicas: %d
                      metrics:
                        - type: Resource
                          resource:
                            name: cpu
                            target:
                              type: Utilization
                              averageUtilization: 70
                        - type: Resource
                          resource:
                            name: memory
                            target:
                              type: Utilization
                              averageUtilization: 80
                    """, service.getName(), namespace, service.getName(),
                    service.getReplicas(), service.getReplicas() * 3));
        }
        return sb.toString();
    }

    private String doubleCpu(String cpu) {
        try {
            if (cpu.endsWith("m")) {
                int val = Integer.parseInt(cpu.replace("m", ""));
                return (val * 2) + "m";
            }
            return cpu;
        } catch (Exception e) {
            return cpu;
        }
    }

    private String doubleMemory(String memory) {
        try {
            if (memory.endsWith("Mi")) {
                int val = Integer.parseInt(memory.replace("Mi", ""));
                return (val * 2) + "Mi";
            } else if (memory.endsWith("Gi")) {
                int val = Integer.parseInt(memory.replace("Gi", ""));
                return (val * 2) + "Gi";
            }
            return memory;
        } catch (Exception e) {
            return memory;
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
                clean = clean.replaceAll("```(?:yaml|yml)?\\s*", "").replaceAll("```\\s*$", "");
            }
            return clean.strip();
        } catch (Exception e) {
            log.error("AI call failed for Kubernetes generation", e);
            throw new IaCGenerationException("Failed to generate Kubernetes manifests: " + e.getMessage(), e);
        }
    }
}
