package com.example.netmon.monitor;

import com.example.netmon.model.SystemMetric;
import com.sun.management.OperatingSystemMXBean;

import java.lang.management.ManagementFactory;

/**
 * Samples system resource allocation (CPU load, memory usage) via the
 * JDK's OperatingSystemMXBean, which wraps the underlying OS APIs.
 */
public class SystemResourceSampler {

    private final OperatingSystemMXBean osBean =
            (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();

    public SystemMetric sample() {
        double cpuLoad = osBean.getCpuLoad(); // 0.0 - 1.0, JDK 17+
        long totalMemory = osBean.getTotalMemorySize();
        long freeMemory = osBean.getFreeMemorySize();
        long usedMemory = totalMemory - freeMemory;

        return new SystemMetric(
                cpuLoad < 0 ? 0.0 : cpuLoad * 100.0,
                usedMemory / (1024 * 1024),
                totalMemory / (1024 * 1024),
                osBean.getAvailableProcessors()
        );
    }
}
