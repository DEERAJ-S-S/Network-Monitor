package com.example.netmon.model;

/**
 * Snapshot of local system resource allocation, sourced from the JVM /
 * OS APIs (java.lang.management + the OperatingSystemMXBean).
 */
public record SystemMetric(
        double cpuLoadPercent,
        long usedMemoryMb,
        long totalMemoryMb,
        int availableProcessors
) {}
