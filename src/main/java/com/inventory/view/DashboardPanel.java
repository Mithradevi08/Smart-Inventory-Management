package com.inventory.view;

import com.inventory.controller.InventoryController;
import com.inventory.model.DashboardStats;
import com.inventory.model.Sale;
import com.inventory.model.StockTransaction;
import com.inventory.util.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;

/**
 * Dashboard displaying live MySQL KPI statistic cards, low-stock banner, and recent activity tables.
 */
public class DashboardPanel extends JPanel implements UiHelpers.RefreshablePanel {

    private final InventoryController controller;
    private final MainFrame mainFrame;

    private JLabel totalProductsVal;
    private JLabel totalCategoriesVal;
    private JLabel totalSuppliersVal;
    private JLabel totalStockQtyVal;
    private JLabel totalSalesVal;
    private JLabel lowStockVal;
    private JLabel alertBannerLabel;
    private JPanel alertBannerPanel;

    private DefaultTableModel recentSalesModel;
    private DefaultTableModel recentTxModel;

    public DashboardPanel(InventoryController controller, MainFrame mainFrame) {
        this.controller = controller;
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(0, 16));
        setBackground(ThemeManager.BG_APP);
        initComponents();
    }

    private void initComponents() {
        JPanel topSection = new JPanel(new BorderLayout(0, 12));
        topSection.setOpaque(false);

        // 6 KPI Cards
        JPanel kpiGrid = new JPanel(new GridLayout(2, 3, 14, 14));
        kpiGrid.setOpaque(false);

        totalProductsVal = createKpiCard(kpiGrid, "Total Products", ThemeManager.NAVY);
        totalCategoriesVal = createKpiCard(kpiGrid, "Total Categories", ThemeManager.NAVY);
        totalSuppliersVal = createKpiCard(kpiGrid, "Total Suppliers", ThemeManager.NAVY);
        totalStockQtyVal = createKpiCard(kpiGrid, "Total Stock Units", ThemeManager.PINK_PRIMARY);
        totalSalesVal = createKpiCard(kpiGrid, "Total Sales Revenue", ThemeManager.SUCCESS_GREEN);
        lowStockVal = createKpiCard(kpiGrid, "Low-Stock Alerts", ThemeManager.DANGER_RED);

        // Low-Stock Alert Banner
        alertBannerPanel = new JPanel(new BorderLayout(12, 0));
        alertBannerPanel.setBackground(ThemeManager.PINK_SOFT);
        alertBannerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.PINK_BORDER, 1),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));
        alertBannerLabel = new JLabel("Checking stock levels...");
        alertBannerLabel.setFont(ThemeManager.FONT_BODY_BOLD);
        alertBannerLabel.setForeground(ThemeManager.PINK_HOVER);

        JButton viewAlertsBtn = ThemeManager.createPrimaryButton("View Low-Stock Items");
        viewAlertsBtn.addActionListener(e -> mainFrame.navigateTo(MainFrame.CARD_LOW_STOCK));
        alertBannerPanel.add(alertBannerLabel, BorderLayout.CENTER);
        alertBannerPanel.add(viewAlertsBtn, BorderLayout.EAST);

        topSection.add(kpiGrid, BorderLayout.CENTER);
        topSection.add(alertBannerPanel, BorderLayout.SOUTH);

        // Bottom Recent Tables
        JPanel tablesGrid = new JPanel(new GridLayout(1, 2, 14, 0));
        tablesGrid.setOpaque(false);

        recentSalesModel = new DefaultTableModel(
                new String[]{"Invoice #", "Customer", "Amount", "Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable recentSalesTable = new JTable(recentSalesModel);
        ThemeManager.styleTable(recentSalesTable);

        JPanel salesCard = ThemeManager.createCardPanel();
        salesCard.setLayout(new BorderLayout(0, 10));
        salesCard.add(ThemeManager.createSectionTitle("Recent Sales"), BorderLayout.NORTH);
        salesCard.add(new JScrollPane(recentSalesTable), BorderLayout.CENTER);

        recentTxModel = new DefaultTableModel(
                new String[]{"Product", "Type", "Qty", "Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable recentTxTable = new JTable(recentTxModel);
        ThemeManager.styleTable(recentTxTable);

        JPanel txCard = ThemeManager.createCardPanel();
        txCard.setLayout(new BorderLayout(0, 10));
        txCard.add(ThemeManager.createSectionTitle("Recent Stock Transactions"), BorderLayout.NORTH);
        txCard.add(new JScrollPane(recentTxTable), BorderLayout.CENTER);

        tablesGrid.add(salesCard);
        tablesGrid.add(txCard);

        add(topSection, BorderLayout.NORTH);
        add(tablesGrid, BorderLayout.CENTER);
    }

    private JLabel createKpiCard(JPanel grid, String title, Color accentColor) {
        JPanel card = ThemeManager.createCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accentColor),
                ThemeManager.createCardBorder()
        ));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(ThemeManager.FONT_SMALL);
        titleLbl.setForeground(ThemeManager.TEXT_MUTED);

        JLabel valueLbl = new JLabel("0");
        valueLbl.setFont(ThemeManager.FONT_KPI);
        valueLbl.setForeground(ThemeManager.NAVY_DARK);

        card.add(titleLbl);
        card.add(Box.createVerticalStrut(6));
        card.add(valueLbl);
        grid.add(card);
        return valueLbl;
    }

    @Override
    public void refreshData() {
        try {
            DashboardStats stats = controller.getDashboardStats();
            totalProductsVal.setText(String.valueOf(stats.getTotalProducts()));
            totalCategoriesVal.setText(String.valueOf(stats.getTotalCategories()));
            totalSuppliersVal.setText(String.valueOf(stats.getTotalSuppliers()));
            totalStockQtyVal.setText(String.valueOf(stats.getTotalStockQuantity()));
            totalSalesVal.setText(UiHelpers.formatMoney(stats.getTotalSalesAmount())
                    + " (" + stats.getTotalSalesCount() + ")");
            lowStockVal.setText(String.valueOf(stats.getLowStockCount()));

            if (stats.getLowStockCount() > 0) {
                alertBannerPanel.setVisible(true);
                alertBannerLabel.setText("Alert: " + stats.getLowStockCount()
                        + " product(s) are at or below minimum stock level!");
            } else {
                alertBannerPanel.setVisible(false);
            }

            recentSalesModel.setRowCount(0);
            for (Sale s : stats.getRecentSales()) {
                recentSalesModel.addRow(new Object[]{
                        s.getInvoiceNumber(),
                        s.getCustomerName(),
                        UiHelpers.formatMoney(s.getTotalAmount()),
                        UiHelpers.formatDateTime(s.getSaleDate())
                });
            }

            recentTxModel.setRowCount(0);
            for (StockTransaction tx : stats.getRecentTransactions()) {
                recentTxModel.addRow(new Object[]{
                        tx.getProductName() + " (" + tx.getProductSku() + ")",
                        tx.getTransactionType().name(),
                        tx.getQuantity(),
                        UiHelpers.formatDateTime(tx.getTransactionDate())
                });
            }
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }
}
