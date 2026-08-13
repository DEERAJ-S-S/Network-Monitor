package com.example.netmon.monitor;

import com.example.netmon.model.HostMetric;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Polls TCP connectivity/latency for a set of "host:port" targets using
 * a single NIO Selector so a large number of hosts can be probed
 * concurrently without spawning a thread per socket (asynchronous
 * socket polling — see the round loop in {@link #pollOnce}).
 */
public class LatencyPoller {

    private static final int CONNECT_TIMEOUT_MS = 2000;

    private final Map<String, Long> connectStartTimes = new ConcurrentHashMap<>();

    /**
     * Attempts a non-blocking TCP connect to every target and reports
     * connect latency (or failure) for each once the round completes.
     *
     * @param targets  "host:port" strings, e.g. "8.8.8.8:53"
     * @param onResult callback invoked once per target with its result
     */
    public void pollOnce(Iterable<String> targets, Consumer<HostMetric> onResult) {
        try (Selector selector = Selector.open()) {
            for (String target : targets) {
                registerTarget(selector, target, onResult);
            }

            long deadline = System.currentTimeMillis() + CONNECT_TIMEOUT_MS + 500;
            while (selector.keys().stream().anyMatch(SelectionKey::isValid) &&
                    System.currentTimeMillis() < deadline) {

                selector.select(200);
                Iterator<SelectionKey> it = selector.selectedKeys().iterator();
                while (it.hasNext()) {
                    SelectionKey key = it.next();
                    it.remove();
                    handleKey(key, onResult);
                }
            }

            // Anything still pending after the deadline is a timeout.
            for (SelectionKey key : selector.keys()) {
                if (key.isValid()) {
                    failTimeout(key, onResult);
                }
            }
        } catch (IOException e) {
            onResult.accept(HostMetric.failure("selector", "Selector error: " + e.getMessage()));
        }
    }

    private void registerTarget(Selector selector, String target, Consumer<HostMetric> onResult) {
        try {
            String[] parts = target.split(":");
            String host = parts[0];
            int port = parts.length > 1 ? Integer.parseInt(parts[1]) : 80;

            SocketChannel channel = SocketChannel.open();
            channel.configureBlocking(false);
            connectStartTimes.put(target, System.nanoTime());
            channel.connect(new InetSocketAddress(host, port));
            SelectionKey key = channel.register(selector, SelectionKey.OP_CONNECT);
            key.attach(target);
        } catch (IOException e) {
            onResult.accept(HostMetric.failure(target, "Connect setup failed: " + e.getMessage()));
        }
    }

    private void handleKey(SelectionKey key, Consumer<HostMetric> onResult) {
        String target = (String) key.attachment();
        SocketChannel channel = (SocketChannel) key.channel();
        try {
            if (key.isConnectable() && channel.finishConnect()) {
                long elapsedMs = (System.nanoTime() - connectStartTimes.getOrDefault(target, System.nanoTime())) / 1_000_000;
                onResult.accept(HostMetric.success(target, elapsedMs));
                key.cancel();
                channel.close();
            }
        } catch (IOException e) {
            onResult.accept(HostMetric.failure(target, "Connection refused / unreachable"));
            key.cancel();
            closeQuietly(channel);
        }
    }

    private void failTimeout(SelectionKey key, Consumer<HostMetric> onResult) {
        String target = (String) key.attachment();
        onResult.accept(HostMetric.failure(target, "Timed out after " + CONNECT_TIMEOUT_MS + "ms"));
        key.cancel();
        closeQuietly((SocketChannel) key.channel());
    }

    private void closeQuietly(SocketChannel channel) {
        try {
            channel.close();
        } catch (IOException ignored) {
            // best-effort cleanup
        }
    }
}
