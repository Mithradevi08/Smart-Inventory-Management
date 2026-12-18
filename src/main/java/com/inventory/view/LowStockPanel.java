package com.inventory.view;

import com.inventory.controller.InventoryController;
import com.inventory.model.Product;
import com.inventory.model.StockTransaction;
import com.inventory.util.ThemeManager;
import com.inventory.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Dedicated Low-Stock Alerts view highlighting products at or below minimum stock levels.
 */
public class LowStockPanel extends JPanel implements UiHelpers.RefreshablePanel {

    private final InventoryController controller;
    private final MainFrame mainFrame;

    private JLabel summaryLabel;
    private DefaultTableModel tableModel;
    private JTable table;
    private List<Product> lowStockProducts = new ArrayList<>();

    public LowStockPanel(InventoryController controller, MainFrame mainFrame) {
        this.controller = controller;
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeManager.BG_APP);
        initComponents();
    }

    private void initComponents() {
        JPanel bannerCard = ThemeManager.createCardPanel();
        bannerCard.setLayout(new BorderLayout(12, 0));
        bannerCard.setBackground(ThemeManager.PINK_SOFT);
        bannerCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.PINK_BORDER, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        summaryLabel = new JLabel("Low-stock alert summary");
        summaryLabel.setFont(ThemeManager.FONT_SUBTITLE);
        summaryLabel.setForeground(ThemeManager.PINK_HOVER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton restockBtn = ThemeManager.createPrimaryButton("Restock Selected (Stock IN)");
        restockBtn.addActionListener(e -> handleQuickRestock());
        actions.add(restockBtn);

        bannerCard.add(summaryLabel, BorderLayout.CENTER);
        bannerCard.add(actions, BorderLayout.EAST);

        JPanel tableCard = ThemeManager.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 10));
        tableCard.add(ThemeManager.createSectionTitle("Products Requiring Reorder"), BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "SKU", "Product Name", "Category", "Supplier",
                        "Available Qty", "Min Level", "Deficit", "Alert Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        table = new JTable(tableModel);
        ThemeManager.styleTable(table);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    boolean outOfStock = row < lowStockProducts.size() && lowStockProducts.get(row).getQuantity() == 0;
                    c.setBackground(outOfStock ? ThemeManager.DANGER_BG : ThemeManager.PINK_SOFT);
                    c.setForeground(outOfStock ? ThemeManager.DANGER_RED : ThemeManager.PINK_HOVER);
                }
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return c;
            }
        });

        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        add(bannerCard, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        try {
            lowStockProducts = controller.getLowStockProducts();
            tableModel.setRowCount(0);
            for (Product p : lowStockProducts) {
                tableModel.addRow(new Object[]{
                        p.getId(),
                        p.getSku(),
                        p.getName(),
                        p.getCategoryName(),
                        p.getSupplierName(),
                        p.getQuantity(),
                        p.getMinStockLevel(),
                        p.getRestockDeficit(),
                        p.getQuantity() == 0 ? "OUT OF STOCK" : "LOW STOCK"
                });
            }
            if (lowStockProducts.isEmpty()) {
                summaryLabel.setText("All products are currently above their minimum stock levels.");
            } else {
                summaryLabel.setText(lowStockProducts.size()
                        + " product(s) are at or below minimum stock level.");
            }
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void handleQuickRestock() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= lowStockProducts.size()) {
            UiHelpers.showError(this, "Please select a low-stock product to restock.");
            return;
        }
        Product product = lowStockProducts.get(row);
        String suggested = String.valueOf(Math.max(10, product.getRestockDeficit() + 5));
        String qtyInput = JOptionPane.showInputDialog(this,
                "Enter Stock IN quantity for " + product.getName() + " (" + product.getSku() + "):",
                suggested);
        if (qtyInput == null) {
            return;
        }
        try {
            int qty = ValidationUtil.parsePositiveInt(qtyInput, "Restock quantity");
            controller.recordStockMovement(product.getId(), StockTransaction.TransactionType.IN,
                    qty, "Low-stock restock");
            UiHelpers.showSuccess(this, "Restocked +" + qty + " units for " + product.getName() + ".");
            refreshData();
            mainFrame.updateLowStockBadge();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }
}
