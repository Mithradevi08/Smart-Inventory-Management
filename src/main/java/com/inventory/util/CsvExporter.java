package com.inventory.util;

import com.inventory.model.ReportData;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Exports tabular reports and summary totals to RFC-4180 compliant CSV files.
 */
public final class CsvExporter {

    private CsvExporter() {
    }

    public static void exportReport(ReportData report, Path destination) throws IOException {
        if (report == null) {
            throw new ValidationException("No report data available to export.");
        }
        if (destination.getParent() != null) {
            Files.createDirectories(destination.getParent());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8)) {
            writer.write(escapeCsv(report.getTitle()));
            writer.newLine();
            writer.write(joinRow(report.getHeaders()));
            writer.newLine();
            for (List<String> row : report.getRows()) {
                writer.write(joinRow(row));
                writer.newLine();
            }
            if (!report.getTotals().isEmpty()) {
                writer.newLine();
                writer.write("Summary Totals");
                writer.newLine();
                for (Map.Entry<String, String> entry : report.getTotals().entrySet()) {
                    writer.write(escapeCsv(entry.getKey()) + "," + escapeCsv(entry.getValue()));
                    writer.newLine();
                }
            }
        }
    }

    private static String joinRow(List<String> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCsv(cells.get(i)));
        }
        return sb.toString();
    }

    public static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean mustQuote = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!mustQuote) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
