package com.example.netmon.ui;

import com.example.netmon.model.HostMetric;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Table model backing the host status grid. Keeps only the latest
 * metric per host, updated in place so the table doesn't grow unbounded.
 */
public class HostTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Host", "Status", "Latency (ms)", "Last Checked", "Detail"};
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final Map<String, HostMetric> rows = new LinkedHashMap<>();

    public void upsert(HostMetric metric) {
        boolean isNew = !rows.containsKey(metric.host());
        rows.put(metric.host(), metric);
        if (isNew) {
            fireTableDataChanged();
        } else {
            fireTableRowsUpdated(indexOf(metric.host()), indexOf(metric.host()));
        }
    }

    private int indexOf(String host) {
        int i = 0;
        for (String key : rows.keySet()) {
            if (key.equals(host)) return i;
            i++;
        }
        return -1;
    }

    @Override
    public int getRowCount() { return rows.size(); }

    @Override
    public int getColumnCount() { return COLUMNS.length; }

    @Override
    public String getColumnName(int column) { return COLUMNS[column]; }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        HostMetric metric = rows.values().stream().skip(rowIndex).findFirst().orElse(null);
        if (metric == null) return "";

        return switch (columnIndex) {
            case 0 -> metric.host();
            case 1 -> metric.reachable() ? "UP" : "DOWN";
            case 2 -> metric.reachable() ? String.valueOf(metric.latencyMs()) : "-";
            case 3 -> TIME_FMT.format(metric.timestamp());
            case 4 -> metric.reachable() ? "" : metric.error();
            default -> "";
        };
    }
}
