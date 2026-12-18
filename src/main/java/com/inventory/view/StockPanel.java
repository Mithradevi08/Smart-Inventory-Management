package com.inventory.view;

import com.inventory.controller.InventoryController;
import com.inventory.model.Product;
import com.inventory.model.StockTransaction;
import com.inventory.util.ThemeManager;
import com.inventory.util.ValidationUtil;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.List;

/**
 * Stock IN / Stock OUT transactional management and history log view.
 */
public class StockPanel extends JPanel implements UiHelpers.RefreshablePanel {

    private final InventoryController controller;
    private final MainFrame mainFrame;

    private JComboBox<Product> productCombo;
    private JComboBox<StockTransaction.TransactionType> typeCombo;
    private JTextField qtyField;
    private JTextField descField;

    private JTextField searchField;
    private JComboBox<String> typeFilterCombo;
    private DefaultTableModel tableModel;

    public StockPanel(InventoryController controller, MainFrame mainFrame) {
        this.controller = controller;
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeManager.BG_APP);
        initComponents();
    }

    private void initComponents() {
        JPanel formCard = ThemeManager.createCardPanel();
        formCard.setLayout(new BorderLayout(0, 10));
        formCard.add(ThemeManager.createSectionTitle("Record Stock Movement (IN / OUT)"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);

        productCombo = new JComboBox<>();
        typeCombo = new JComboBox<>(StockTransaction.TransactionType.values());
        qtyField = new JTextField(16);
        descField = new JTextField(28);

        UiHelpers.addFormField(form, 0, "Select Product*", productCombo);
        UiHelpers.addFormField(form, 1, "Transaction Type*", typeCombo);
        UiHelpers.addFormField(form, 2, "Quantity*", qtyField);
        UiHelpers.addFormField(form, 3, "Description / Note", descField);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnRow.setOpaque(false);

        JButton submitBtn = ThemeManager.createPrimaryButton("Submit Stock Transaction");
        submitBtn.addActionListener(e -> handleRecordStock());
        JButton clearBtn = ThemeManager.createSecondaryButton("Clear");
        clearBtn.addActionListener(e -> {
            qtyField.setText("");
            descField.setText("");
        });

        btnRow.add(submitBtn);
        btnRow.add(clearBtn);

        formCard.add(form, BorderLayout.CENTER);
        formCard.add(btnRow, BorderLayout.SOUTH);

        // History Card
        JPanel historyCard = ThemeManager.createCardPanel();
        historyCard.setLayout(new BorderLayout(0, 10));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        topRow.add(ThemeManager.createSectionTitle("Stock Transaction History"), BorderLayout.WEST);

        JPanel filterControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterControls.setOpaque(false);
        searchField = new JTextField(16);
        typeFilterCombo = new JComboBox<>(new String[]{"ALL", "IN", "OUT"});
        JButton filterBtn = ThemeManager.createNavyButton("Filter");
        filterBtn.addActionListener(e -> loadTransactions());
        JButton resetBtn = ThemeManager.createSecondaryButton("Reset");
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            typeFilterCombo.setSelectedIndex(0);
            loadTransactions();
        });

        filterControls.add(new JLabel("Search:"));
        filterControls.add(searchField);
        filterControls.add(new JLabel("Type:"));
        filterControls.add(typeFilterCombo);
        filterControls.add(filterBtn);
        filterControls.add(resetBtn);
        topRow.add(filterControls, BorderLayout.EAST);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Date", "SKU", "Product", "Type", "Quantity", "Performed By", "Description"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable table = new JTable(tableModel);
        ThemeManager.styleTable(table);

        historyCard.add(topRow, BorderLayout.NORTH);
        historyCard.add(new JScrollPane(table), BorderLayout.CENTER);

        add(formCard, BorderLayout.NORTH);
        add(historyCard, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        loadProducts();
        loadTransactions();
    }

    private void loadProducts() {
        try {
            Product prev = (Product) productCombo.getSelectedItem();
            productCombo.removeAllItems();
            List<Product> products = controller.searchProducts(null, null, null, false);
            for (Product p : products) {
                productCombo.addItem(p);
            }
            if (prev != null) {
                UiHelpers.selectComboItemByPredicate(productCombo, p -> p.getId() == prev.getId());
            }
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void loadTransactions() {
        try {
            String selectedType = (String) typeFilterCombo.getSelectedItem();
            StockTransaction.TransactionType type = "ALL".equals(selectedType) || selectedType == null
                    ? null : StockTransaction.TransactionType.valueOf(selectedType);
            List<StockTransaction> txs = controller.listStockTransactions(searchField.getText(), type);
            tableModel.setRowCount(0);
            for (StockTransaction tx : txs) {
                tableModel.addRow(new Object[]{
                        tx.getId(),
                        UiHelpers.formatDateTime(tx.getTransactionDate()),
                        tx.getProductSku(),
                        tx.getProductName(),
                        tx.getTransactionType().name(),
                        tx.getQuantity(),
                        tx.getPerformedByName(),
                        tx.getDescription()
                });
            }
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void handleRecordStock() {
        Product selected = (Product) productCombo.getSelectedItem();
        if (selected == null) {
            UiHelpers.showError(this, "Please add a product before recording stock movements.");
            return;
        }
        try {
            int qty = ValidationUtil.parsePositiveInt(qtyField.getText(), "Quantity");
            StockTransaction.TransactionType type = (StockTransaction.TransactionType) typeCombo.getSelectedItem();
            controller.recordStockMovement(selected.getId(), type, qty, descField.getText());
            UiHelpers.showSuccess(this, "Stock " + type + " recorded and product quantity updated.");
            qtyField.setText("");
            descField.setText("");
            refreshData();
            mainFrame.updateLowStockBadge();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }
}
