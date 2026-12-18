package com.inventory.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabular report container with column headers, data rows, and summary totals.
 */
public class ReportData {
    private final String title;
    private final List<String> headers;
    private final List<List<String>> rows;
    private final Map<String, String> totals;

    public ReportData(String title, List<String> headers) {
        this.title = title;
        this.headers = new ArrayList<>(headers);
        this.rows = new ArrayList<>();
        this.totals = new LinkedHashMap<>();
    }

    public void addRow(List<String> row) {
        rows.add(new ArrayList<>(row));
    }

    public void addTotal(String label, String value) {
        totals.put(label, value);
    }

    public String getTitle() {
        return title;
    }

    public List<String> getHeaders() {
        return headers;
    }

    public List<List<String>> getRows() {
        return rows;
    }

    public Map<String, String> getTotals() {
        return totals;
    }
}
