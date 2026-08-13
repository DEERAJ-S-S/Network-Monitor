package com.example.netmon.model;

import java.time.Instant;

/**
 * Immutable snapshot of the latest measurement for one monitored host.
 */
public record HostMetric(
        String host,
        boolean reachable,
        long latencyMs,
        Instant timestamp,
        String error
) {
    public static HostMetric success(String host, long latencyMs) {
        return new HostMetric(host, true, latencyMs, Instant.now(), null);
    }

    public static HostMetric failure(String host, String error) {
        return new HostMetric(host, false, -1, Instant.now(), error);
    }
}
