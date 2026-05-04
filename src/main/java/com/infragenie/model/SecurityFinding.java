package com.infragenie.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a security finding or recommendation for generated IaC.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityFinding {

    public enum Severity {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    private Severity severity;
    private String resource;
    private String finding;
    private String recommendation;
}

