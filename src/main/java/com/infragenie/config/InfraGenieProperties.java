package com.infragenie.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "infragenie")
public class InfraGenieProperties {

    private List<String> supportedProviders;
    private List<String> supportedOutputs;
    private SecurityProperties security = new SecurityProperties();

    public List<String> getSupportedProviders() {
        return supportedProviders;
    }

    public void setSupportedProviders(List<String> supportedProviders) {
        this.supportedProviders = supportedProviders;
    }

    public List<String> getSupportedOutputs() {
        return supportedOutputs;
    }

    public void setSupportedOutputs(List<String> supportedOutputs) {
        this.supportedOutputs = supportedOutputs;
    }

    public SecurityProperties getSecurity() {
        return security;
    }

    public void setSecurity(SecurityProperties security) {
        this.security = security;
    }

    public static class SecurityProperties {
        private boolean enforceBestPractices = true;
        private boolean scanOnGenerate = true;

        public boolean isEnforceBestPractices() {
            return enforceBestPractices;
        }

        public void setEnforceBestPractices(boolean enforceBestPractices) {
            this.enforceBestPractices = enforceBestPractices;
        }

        public boolean isScanOnGenerate() {
            return scanOnGenerate;
        }

        public void setScanOnGenerate(boolean scanOnGenerate) {
            this.scanOnGenerate = scanOnGenerate;
        }
    }
}

