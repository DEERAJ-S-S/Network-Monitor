package com.example.netmon.ui;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedList;

/**
 * Lightweight scrolling line chart (no external charting library) used
 * to show recent CPU load history. Keeps a fixed-size ring buffer of
 * samples so painting stays cheap even after hours of uptime.
 */
public class LiveLineChart extends JPanel {

    private final LinkedList<Double> samples = new LinkedList<>();
    private final int maxSamples;
    private final double maxValue;
    private final String label;

    public LiveLineChart(String label, int maxSamples, double maxValue) {
        this.label = label;
        this.maxSamples = maxSamples;
        this.maxValue = maxValue;
        setPreferredSize(new Dimension(300, 120));
        setBackground(Color.WHITE);
    }

    public void addSample(double value) {
        samples.addLast(value);
        if (samples.size() > maxSamples) {
            samples.removeFirst();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        g2.setColor(new Color(230, 230, 230));
        for (int i = 1; i <= 4; i++) {
            int y = height * i / 5;
            g2.drawLine(0, y, width, y);
        }

        g2.setColor(Color.DARK_GRAY);
        g2.drawString(label, 8, 16);

        if (samples.size() < 2) return;

        g2.setColor(new Color(30, 120, 220));
        int n = samples.size();
        double stepX = (double) width / (maxSamples - 1);
        int prevX = 0, prevY = height;
        int i = maxSamples - n;

        for (double sample : samples) {
            int x = (int) (i * stepX);
            int y = (int) (height - (Math.min(sample, maxValue) / maxValue) * (height - 20)) - 2;
            if (i > maxSamples - n) {
                g2.drawLine(prevX, prevY, x, y);
            }
            prevX = x;
            prevY = y;
            i++;
        }
    }
}
