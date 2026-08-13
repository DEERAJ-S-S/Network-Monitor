package com.example.netmon;

import com.example.netmon.model.SystemMetric;
import com.example.netmon.monitor.MonitorScheduler;
import com.example.netmon.ui.HostTableModel;
import com.example.netmon.ui.LiveLineChart;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Entry point + main window for the desktop network monitoring tool.
 * All polling happens on background threads (see MonitorScheduler);
 * this class only ever touches Swing components from the EDT.
 */
public class MonitorApp extends JFrame {

    private static final List<String> DEFAULT_TARGETS = List.of(
            "8.8.8.8:53",        // Google DNS
            "1.1.1.1:53",        // Cloudflare DNS
            "github.com:443",
            "example.com:80"
    );
    private static final int POLL_INTERVAL_SECONDS = 5;

    private final MonitorScheduler scheduler = new MonitorScheduler();
    private final HostTableModel tableModel = new HostTableModel();
    private final LiveLineChart cpuChart = new LiveLineChart("CPU Load %", 60, 100);
    private final JLabel memoryLabel = new JLabel("Memory: -");
    private final JLabel processorsLabel = new JLabel("Cores: -");

    public MonitorApp() {
        super("Infrastructure & Network Monitor");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);
        buildUi();
    }

    private void buildUi() {
        setLayout(new BorderLayout(8, 8));

        JTable table = new JTable(tableModel);
        table.setRowHeight(24);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel sidePanel = new JPanel();
        sidePanel.setLayout(new BoxLayout(sidePanel, BoxLayout.Y_AXIS));
        sidePanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        sidePanel.add(new JLabel("System Resources"));
        sidePanel.add(Box.createVerticalStrut(8));
        sidePanel.add(cpuChart);
        sidePanel.add(Box.createVerticalStrut(8));
        sidePanel.add(memoryLabel);
        sidePanel.add(processorsLabel);
        add(sidePanel, BorderLayout.EAST);

        JLabel statusBar = new JLabel("Polling " + DEFAULT_TARGETS.size() +
                " targets every " + POLL_INTERVAL_SECONDS + "s");
        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        add(statusBar, BorderLayout.SOUTH);
    }

    private void startMonitoring() {
        scheduler.start(
                DEFAULT_TARGETS,
                POLL_INTERVAL_SECONDS,
                tableModel::upsert,
                this::onSystemSample
        );
    }

    private void onSystemSample(SystemMetric metric) {
        cpuChart.addSample(metric.cpuLoadPercent());
        memoryLabel.setText(String.format("Memory: %d MB / %d MB",
                metric.usedMemoryMb(), metric.totalMemoryMb()));
        processorsLabel.setText("Cores: " + metric.availableProcessors());
    }

    @Override
    public void dispose() {
        scheduler.stop();
        super.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MonitorApp app = new MonitorApp();
            app.setVisible(true);
            app.startMonitoring();
        });
    }
}
