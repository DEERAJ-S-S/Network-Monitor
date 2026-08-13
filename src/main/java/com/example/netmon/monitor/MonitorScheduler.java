package com.example.netmon.monitor;

import com.example.netmon.model.HostMetric;
import com.example.netmon.model.SystemMetric;

import java.util.List;
import java.util.concurrent.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Coordinates periodic network + system polling on background threads
 * so the Swing Event Dispatch Thread (EDT) is never blocked. Network
 * polling itself is asynchronous (single selector, see LatencyPoller);
 * this scheduler is what keeps that polling running on a fixed cadence
 * without hanging the UI, and marshals results back to the EDT.
 */
public class MonitorScheduler {

    private final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(2, r -> {
                Thread t = new Thread(r, "netmon-scheduler");
                t.setDaemon(true);
                return t;
            });

    private final ExecutorService pollWorker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "netmon-poller");
        t.setDaemon(true);
        return t;
    });

    private final LatencyPoller latencyPoller = new LatencyPoller();
    private final SystemResourceSampler resourceSampler = new SystemResourceSampler();

    private ScheduledFuture<?> networkTask;
    private ScheduledFuture<?> systemTask;

    /**
     * @param targets           "host:port" strings to probe every interval
     * @param intervalSeconds   polling cadence
     * @param onHostResult      invoked (on the EDT) per host result
     * @param onSystemSample    invoked (on the EDT) per system resource sample
     */
    public void start(List<String> targets, int intervalSeconds,
                       Consumer<HostMetric> onHostResult,
                       Consumer<SystemMetric> onSystemSample) {

        networkTask = scheduler.scheduleAtFixedRate(() ->
                pollWorker.submit(() ->
                        latencyPoller.pollOnce(targets, metric ->
                                javax.swing.SwingUtilities.invokeLater(() -> onHostResult.accept(metric))
                        )
                ), 0, intervalSeconds, TimeUnit.SECONDS);

        systemTask = scheduler.scheduleAtFixedRate(() -> {
            SystemMetric metric = resourceSampler.sample();
            javax.swing.SwingUtilities.invokeLater(() -> onSystemSample.accept(metric));
        }, 0, intervalSeconds, TimeUnit.SECONDS);
    }

    public void stop() {
        if (networkTask != null) networkTask.cancel(false);
        if (systemTask != null) systemTask.cancel(false);
        pollWorker.shutdownNow();
        scheduler.shutdownNow();
    }
}
