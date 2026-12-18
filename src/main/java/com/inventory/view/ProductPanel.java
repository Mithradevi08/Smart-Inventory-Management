package com.inventory.view;

import com.inventory.controller.InventoryController;
import com.inventory.model.Category;
import com.inventory.model.Product;
import com.inventory.model.Supplier;
import com.inventory.util.ThemeManager;
import com.inventory.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Product Management and Search/Filter view with low-stock row highlighting.
 */
public class ProductPanel extends JPanel implements UiHelpers.RefreshablePanel {

    private final InventoryController controller;
    private final MainFrame mainFrame;

    private JTextField searchField;
    private JComboBox<Category> categoryFilterCombo;
    private JComboBox<Supplier> supplierFilterCombo;
    private JCheckBox lowStockCheck;
    private DefaultTableModel tableModel;
    private JTable table;
    private List<Product> currentRows = new ArrayList<>();

    public ProductPanel(InventoryController controller, MainFrame mainFrame) {
        this.controller = controller;
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeManager.BG_APP);
        initComponents();
    }

    private void initComponents() {
        // Filter + Action Card
        JPanel topCard = ThemeManager.createCardPanel();
        topCard.setLayout(new BorderLayout(0, 10));

        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        filterRow.setOpaque(false);

        searchField = new JTextField(18);
        searchField.setToolTipText("Search by Product Name or SKU");
        categoryFilterCombo = new JComboBox<>();
        supplierFilterCombo = new JComboBox<>();
        lowStockCheck = new JCheckBox("Low Stock Only");
        lowStockCheck.setOpaque(false);
        lowStockCheck.setFont(ThemeManager.FONT_BODY);

        JButton searchBtn = ThemeManager.createNavyButton("Search / Filter");
        searchBtn.addActionListener(e -> loadProducts());

        JButton resetBtn = ThemeManager.createSecondaryButton("Reset");
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            if (categoryFilterCombo.getItemCount() > 0) {
                categoryFilterCombo.setSelectedIndex(0);
            }
            if (supplierFilterCombo.getItemCount() > 0) {
                supplierFilterCombo.setSelectedIndex(0);
            }
            lowStockCheck.setSelected(false);
            loadProducts();
        });

        filterRow.add(new JLabel("Search (Name/SKU):"));
        filterRow.add(searchField);
        filterRow.add(new JLabel("Category:"));
        filterRow.add(categoryFilterCombo);
        filterRow.add(new JLabel("Supplier:"));
        filterRow.add(supplierFilterCombo);
        filterRow.add(lowStockCheck);
        filterRow.add(searchBtn);
        filterRow.add(resetBtn);

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actionRow.setOpaque(false);

        JButton addBtn = ThemeManager.createPrimaryButton("+ Add Product");
        addBtn.addActionListener(e -> openProductDialog(null));

        JButton editBtn = ThemeManager.createNavyButton("Edit Selected");
        editBtn.addActionListener(e -> {
            Product selected = getSelectedProduct();
            if (selected != null) {
                openProductDialog(selected);
            }
        });

        JButton deleteBtn = ThemeManager.createDangerButton("Delete Selected");
        deleteBtn.addActionListener(e -> deleteSelectedProduct());

        actionRow.add(addBtn);
        actionRow.add(editBtn);
        actionRow.add(deleteBtn);

        topCard.add(filterRow, BorderLayout.NORTH);
        topCard.add(actionRow, BorderLayout.SOUTH);

        // Table Card
        JPanel tableCard = ThemeManager.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));

        tableModel = new DefaultTableModel(
                new String[]{"ID", "SKU", "Product Name", "Category", "Supplier",
                        "Purchase Price", "Selling Price", "Qty", "Min Stock", "Status"}, 0) {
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
                boolean low = row < currentRows.size() && currentRows.get(row).isLowStock();
                if (!isSelected) {
                    if (low) {
                        c.setBackground(ThemeManager.PINK_SOFT);
                        c.setForeground(ThemeManager.PINK_HOVER);
                    } else {
                        c.setBackground(row % 2 == 0 ? ThemeManager.BG_WHITE : new java.awt.Color(249, 250, 253));
                        c.setForeground(ThemeManager.TEXT_PRIMARY);
                    }
                }
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return c;
            }
        });

        tableCard.add(ThemeManager.createSectionTitle("Products Inventory"), BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        add(topCard, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        loadFilters();
        loadProducts();
    }

    private void loadFilters() {
        try {
            Category prevCat = (Category) categoryFilterCombo.getSelectedItem();
            Supplier prevSup = (Supplier) supplierFilterCombo.getSelectedItem();

            categoryFilterCombo.removeAllItems();
            categoryFilterCombo.addItem(new Category(0, "All Categories", ""));
            for (Category c : controller.listCategories(null)) {
                categoryFilterCombo.addItem(c);
            }
            if (prevCat != null) {
                UiHelpers.selectComboItemByPredicate(categoryFilterCombo, c -> c.getId() == prevCat.getId());
            }

            supplierFilterCombo.removeAllItems();
            supplierFilterCombo.addItem(new Supplier(0, "All Suppliers", "", "", ""));
            for (Supplier s : controller.listSuppliers(null)) {
                supplierFilterCombo.addItem(s);
            }
            if (prevSup != null) {
                UiHelpers.selectComboItemByPredicate(supplierFilterCombo, s -> s.getId() == prevSup.getId());
            }
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void loadProducts() {
        try {
            String keyword = searchField.getText();
            Category cat = (Category) categoryFilterCombo.getSelectedItem();
            Supplier sup = (Supplier) supplierFilterCombo.getSelectedItem();
            Integer catId = cat != null && cat.getId() > 0 ? cat.getId() : null;
            Integer supId = sup != null && sup.getId() > 0 ? sup.getId() : null;
            boolean lowOnly = lowStockCheck.isSelected();

            currentRows = controller.searchProducts(keyword, catId, supId, lowOnly);
            tableModel.setRowCount(0);
            for (Product p : currentRows) {
                tableModel.addRow(new Object[]{
                        p.getId(),
                        p.getSku(),
                        p.getName(),
                        p.getCategoryName(),
                        p.getSupplierName(),
                        UiHelpers.formatMoney(p.getPurchasePrice()),
                        UiHelpers.formatMoney(p.getSellingPrice()),
                        p.getQuantity(),
                        p.getMinStockLevel(),
                        p.isLowStock() ? "LOW STOCK" : "IN STOCK"
                });
            }
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private Product getSelectedProduct() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= currentRows.size()) {
            UiHelpers.showError(this, "Please select a product from the table first.");
            return null;
        }
        return currentRows.get(row);
    }

    private void deleteSelectedProduct() {
        Product selected = getSelectedProduct();
        if (selected == null) {
            return;
        }
        if (!UiHelpers.confirm(this,
                "Delete product '" + selected.getName() + "' (" + selected.getSku() + ")?",
                "Confirm Delete")) {
            return;
        }
        try {
            controller.deleteProduct(selected.getId());
            UiHelpers.showSuccess(this, "Product deleted successfully.");
            loadProducts();
            mainFrame.updateLowStockBadge();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void openProductDialog(Product existing) {
        List<Category> categories;
        List<Supplier> suppliers;
        try {
            categories = controller.listCategories(null);
            suppliers = controller.listSuppliers(null);
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
            return;
        }
        if (categories.isEmpty() || suppliers.isEmpty()) {
            UiHelpers.showError(this, "Please create at least one Category and one Supplier first.");
            return;
        }

        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, existing == null ? "Add New Product" : "Update Product", true);
        dialog.setLayout(new BorderLayout(0, 12));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(ThemeManager.BG_WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));

        JTextField nameField = new JTextField(22);
        JTextField skuField = new JTextField(22);
        JComboBox<Category> catCombo = new JComboBox<>(categories.toArray(new Category[0]));
        JComboBox<Supplier> supCombo = new JComboBox<>(suppliers.toArray(new Supplier[0]));
        JTextField purchaseField = new JTextField(22);
        JTextField sellingField = new JTextField(22);
        JTextField qtyField = new JTextField(22);
        JTextField minStockField = new JTextField(22);

        if (existing != null) {
            nameField.setText(existing.getName());
            skuField.setText(existing.getSku());
            UiHelpers.selectComboItemByPredicate(catCombo, c -> c.getId() == existing.getCategoryId());
            UiHelpers.selectComboItemByPredicate(supCombo, s -> s.getId() == existing.getSupplierId());
            purchaseField.setText(existing.getPurchasePrice().toPlainString());
            sellingField.setText(existing.getSellingPrice().toPlainString());
            qtyField.setText(String.valueOf(existing.getQuantity()));
            minStockField.setText(String.valueOf(existing.getMinStockLevel()));
        } else {
            qtyField.setText("0");
            minStockField.setText("5");
        }

        UiHelpers.addFormField(form, 0, "Product Name*", nameField);
        UiHelpers.addFormField(form, 1, "SKU Code*", skuField);
        UiHelpers.addFormField(form, 2, "Category*", catCombo);
        UiHelpers.addFormField(form, 3, "Supplier*", supCombo);
        UiHelpers.addFormField(form, 4, "Purchase Price*", purchaseField);
        UiHelpers.addFormField(form, 5, "Selling Price*", sellingField);
        UiHelpers.addFormField(form, 6, "Available Quantity*", qtyField);
        UiHelpers.addFormField(form, 7, "Min Stock Level*", minStockField);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        btnRow.setBackground(ThemeManager.BG_WHITE);

        JButton cancelBtn = ThemeManager.createSecondaryButton("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = ThemeManager.createPrimaryButton(existing == null ? "Save Product" : "Update Product");
        saveBtn.addActionListener(e -> {
            try {
                Category cat = (Category) catCombo.getSelectedItem();
                Supplier sup = (Supplier) supCombo.getSelectedItem();
                BigDecimal purchasePrice = ValidationUtil.parseNonNegativeDecimal(purchaseField.getText(), "Purchase price");
                BigDecimal sellingPrice = ValidationUtil.parseNonNegativeDecimal(sellingField.getText(), "Selling price");
                int qty = ValidationUtil.parseNonNegativeInt(qtyField.getText(), "Available quantity");
                int minLevel = ValidationUtil.parseNonNegativeInt(minStockField.getText(), "Minimum stock level");

                if (existing == null) {
                    controller.createProduct(nameField.getText(), skuField.getText(),
                            cat.getId(), sup.getId(), purchasePrice, sellingPrice, qty, minLevel);
                    UiHelpers.showSuccess(dialog, "Product added successfully.");
                } else {
                    controller.updateProduct(existing.getId(), nameField.getText(), skuField.getText(),
                            cat.getId(), sup.getId(), purchasePrice, sellingPrice, qty, minLevel);
                    UiHelpers.showSuccess(dialog, "Product updated successfully.");
                }
                dialog.dispose();
                loadProducts();
                mainFrame.updateLowStockBadge();
            } catch (Exception ex) {
                UiHelpers.showError(dialog, ex);
            }
        });

        btnRow.add(cancelBtn);
        btnRow.add(saveBtn);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(btnRow, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }
}
