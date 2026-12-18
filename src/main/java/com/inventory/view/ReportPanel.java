package com.inventory.view;

import com.inventory.controller.InventoryController;
import com.inventory.model.ReportData;
import com.inventory.service.ReportService;
import com.inventory.util.ThemeManager;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Business Reports generator and CSV exporter using live database records.
 */
public class ReportPanel extends JPanel implements UiHelpers.RefreshablePanel {

    private final InventoryController controller;

    private JComboBox<ReportService.ReportType> reportTypeCombo;
    private DefaultTableModel tableModel;
    private JLabel reportTitleLabel;
    private JLabel totalsLabel;
    private ReportData currentReport;

    public ReportPanel(InventoryController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeManager.BG_APP);
        initComponents();
    }

    private void initComponents() {
        JPanel controlCard = ThemeManager.createCardPanel();
        controlCard.setLayout(new BorderLayout(10, 8));

        JPanel leftControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftControls.setOpaque(false);
        reportTypeCombo = new JComboBox<>(ReportService.ReportType.values());

        JButton generateBtn = ThemeManager.createNavyButton("Generate Report");
        generateBtn.addActionListener(e -> generateSelectedReport());

        JButton exportBtn = ThemeManager.createPrimaryButton("Export to CSV");
        exportBtn.addActionListener(e -> exportCsv());

        leftControls.add(new JLabel("Report Type:"));
        leftControls.add(reportTypeCombo);
        leftControls.add(generateBtn);
        leftControls.add(exportBtn);

        totalsLabel = new JLabel("Select a report type and click Generate Report.");
        totalsLabel.setFont(ThemeManager.FONT_BODY_BOLD);
        totalsLabel.setForeground(ThemeManager.NAVY_DARK);

        controlCard.add(leftControls, BorderLayout.NORTH);
        controlCard.add(totalsLabel, BorderLayout.SOUTH);

        JPanel tableCard = ThemeManager.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 10));
        reportTitleLabel = ThemeManager.createSectionTitle("Report Preview");

        tableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable table = new JTable(tableModel);
        ThemeManager.styleTable(table);

        tableCard.add(reportTitleLabel, BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        add(controlCard, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        generateSelectedReport();
    }

    private void generateSelectedReport() {
        try {
            ReportService.ReportType type = (ReportService.ReportType) reportTypeCombo.getSelectedItem();
            if (type == null) {
                return;
            }
            currentReport = controller.generateReport(type);
            reportTitleLabel.setText(currentReport.getTitle());

            tableModel.setColumnIdentifiers(currentReport.getHeaders().toArray(new String[0]));
            tableModel.setRowCount(0);
            for (List<String> row : currentReport.getRows()) {
                tableModel.addRow(row.toArray(new Object[0]));
            }

            StringBuilder totalsText = new StringBuilder("Summary Totals:  ");
            int i = 0;
            for (Map.Entry<String, String> entry : currentReport.getTotals().entrySet()) {
                if (i++ > 0) {
                    totalsText.append("   |   ");
                }
                totalsText.append(entry.getKey()).append(": ").append(entry.getValue());
            }
            totalsLabel.setText(totalsText.toString());
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void exportCsv() {
        if (currentReport == null) {
            generateSelectedReport();
        }
        if (currentReport == null) {
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Report to CSV");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        String defaultName = currentReport.getTitle().toLowerCase().replaceAll("[^a-z0-9]+", "_") + ".csv";
        chooser.setSelectedFile(new File("exports", defaultName));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            Path path = file.getName().toLowerCase().endsWith(".csv")
                    ? file.toPath()
                    : Path.of(file.getAbsolutePath() + ".csv");
            try {
                controller.exportReportToCsv(currentReport, path);
                UiHelpers.showSuccess(this, "Report exported successfully to:\n" + path.toAbsolutePath());
            } catch (Exception ex) {
                UiHelpers.showError(this, ex);
            }
        }
    }
}
