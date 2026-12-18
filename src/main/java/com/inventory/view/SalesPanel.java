package com.inventory.view;

import com.inventory.controller.InventoryController;
import com.inventory.model.Product;
import com.inventory.model.Sale;
import com.inventory.model.SaleItem;
import com.inventory.util.ThemeManager;
import com.inventory.util.ValidationUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Sales POS builder, automatic stock deduction, sales history search, and invoice viewer.
 */
public class SalesPanel extends JPanel implements UiHelpers.RefreshablePanel {

    private final InventoryController controller;
    private final MainFrame mainFrame;

    private JTextField customerField;
    private JComboBox<Product> productCombo;
    private JTextField qtyField;
    private DefaultTableModel cartModel;
    private JTable cartTable;
    private JLabel totalLabel;
    private final List<SaleItem> cartItems = new ArrayList<>();

    private JTextField invoiceSearchField;
    private DefaultTableModel historyModel;
    private JTable historyTable;
    private List<Sale> salesHistory = new ArrayList<>();

    private JLabel invoiceHeaderLabel;
    private DefaultTableModel invoiceItemsModel;

    public SalesPanel(InventoryController controller, MainFrame mainFrame) {
        this.controller = controller;
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeManager.BG_APP);
        initComponents();
    }

    private void initComponents() {
        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildPosCard(), buildHistoryAndInvoiceCard());
        mainSplit.setResizeWeight(0.47);
        mainSplit.setDividerSize(10);
        mainSplit.setBorder(null);
        mainSplit.setOpaque(false);
        add(mainSplit, BorderLayout.CENTER);
    }

    private JPanel buildPosCard() {
        JPanel card = ThemeManager.createCardPanel();
        card.setLayout(new BorderLayout(0, 12));
        card.add(ThemeManager.createSectionTitle("Create New Sale & Invoice"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        customerField = new JTextField("Walk-in Customer", 20);
        productCombo = new JComboBox<>();
        qtyField = new JTextField("1", 10);

        UiHelpers.addFormField(form, 0, "Customer Name", customerField);
        UiHelpers.addFormField(form, 1, "Select Product*", productCombo);
        UiHelpers.addFormField(form, 2, "Quantity*", qtyField);

        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        addRow.setOpaque(false);
        JButton addToCartBtn = ThemeManager.createNavyButton("Add Item to Cart");
        addToCartBtn.addActionListener(e -> handleAddToCart());
        JButton removeBtn = ThemeManager.createSecondaryButton("Remove Selected");
        removeBtn.addActionListener(e -> handleRemoveFromCart());
        addRow.add(addToCartBtn);
        addRow.add(removeBtn);

        JPanel topWrapper = new JPanel(new BorderLayout(0, 6));
        topWrapper.setOpaque(false);
        topWrapper.add(form, BorderLayout.CENTER);
        topWrapper.add(addRow, BorderLayout.SOUTH);

        cartModel = new DefaultTableModel(
                new String[]{"SKU", "Product", "Unit Price", "Qty", "Subtotal"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        cartTable = new JTable(cartModel);
        ThemeManager.styleTable(cartTable);

        JPanel centerWrapper = new JPanel(new BorderLayout(0, 8));
        centerWrapper.setOpaque(false);
        centerWrapper.add(topWrapper, BorderLayout.NORTH);
        centerWrapper.add(new JScrollPane(cartTable), BorderLayout.CENTER);

        // Footer Total + Complete Sale
        JPanel footer = new JPanel(new BorderLayout(8, 8));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, ThemeManager.BORDER_SUBTLE));

        totalLabel = new JLabel("Total: $0.00");
        totalLabel.setFont(ThemeManager.FONT_TITLE);
        totalLabel.setForeground(ThemeManager.NAVY_DARK);

        JPanel checkoutBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        checkoutBtns.setOpaque(false);
        JButton clearCartBtn = ThemeManager.createSecondaryButton("Clear Cart");
        clearCartBtn.addActionListener(e -> clearCart());
        JButton completeBtn = ThemeManager.createPrimaryButton("Complete Sale & Generate Invoice");
        completeBtn.addActionListener(e -> handleCompleteSale());
        checkoutBtns.add(clearCartBtn);
        checkoutBtns.add(completeBtn);

        footer.add(totalLabel, BorderLayout.WEST);
        footer.add(checkoutBtns, BorderLayout.EAST);

        card.add(centerWrapper, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildHistoryAndInvoiceCard() {
        JPanel container = new JPanel(new GridLayout(2, 1, 0, 12));
        container.setOpaque(false);

        // Sales History Card
        JPanel historyCard = ThemeManager.createCardPanel();
        historyCard.setLayout(new BorderLayout(0, 8));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.add(ThemeManager.createSectionTitle("Sales History"), BorderLayout.WEST);

        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        searchRow.setOpaque(false);
        invoiceSearchField = new JTextField(14);
        invoiceSearchField.setToolTipText("Search by Invoice # or Customer");
        JButton searchBtn = ThemeManager.createNavyButton("Search");
        searchBtn.addActionListener(e -> loadSalesHistory());
        JButton resetBtn = ThemeManager.createSecondaryButton("Reset");
        resetBtn.addActionListener(e -> {
            invoiceSearchField.setText("");
            loadSalesHistory();
        });
        searchRow.add(new JLabel("Invoice #:"));
        searchRow.add(invoiceSearchField);
        searchRow.add(searchBtn);
        searchRow.add(resetBtn);
        topBar.add(searchRow, BorderLayout.EAST);

        historyModel = new DefaultTableModel(
                new String[]{"ID", "Invoice #", "Customer", "Total", "Sold By", "Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        historyTable = new JTable(historyModel);
        ThemeManager.styleTable(historyTable);
        historyTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedInvoiceDetails();
            }
        });

        historyCard.add(topBar, BorderLayout.NORTH);
        historyCard.add(new JScrollPane(historyTable), BorderLayout.CENTER);

        // Invoice Details Card
        JPanel invoiceCard = ThemeManager.createCardPanel();
        invoiceCard.setLayout(new BorderLayout(0, 8));

        JPanel invTop = new JPanel(new BorderLayout());
        invTop.setOpaque(false);
        invTop.add(ThemeManager.createSectionTitle("Invoice Details"), BorderLayout.WEST);
        invoiceHeaderLabel = new JLabel("Select a sale above to view invoice items.");
        invoiceHeaderLabel.setFont(ThemeManager.FONT_SMALL);
        invoiceHeaderLabel.setForeground(ThemeManager.TEXT_MUTED);
        invTop.add(invoiceHeaderLabel, BorderLayout.SOUTH);

        invoiceItemsModel = new DefaultTableModel(
                new String[]{"SKU", "Product", "Unit Price", "Qty", "Subtotal"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable invoiceItemsTable = new JTable(invoiceItemsModel);
        ThemeManager.styleTable(invoiceItemsTable);

        invoiceCard.add(invTop, BorderLayout.NORTH);
        invoiceCard.add(new JScrollPane(invoiceItemsTable), BorderLayout.CENTER);

        container.add(historyCard);
        container.add(invoiceCard);
        return container;
    }

    @Override
    public void refreshData() {
        loadProducts();
        loadSalesHistory();
    }

    private void loadProducts() {
        try {
            Product prev = (Product) productCombo.getSelectedItem();
            productCombo.removeAllItems();
            for (Product p : controller.searchProducts(null, null, null, false)) {
                productCombo.addItem(p);
            }
            if (prev != null) {
                UiHelpers.selectComboItemByPredicate(productCombo, p -> p.getId() == prev.getId());
            }
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void loadSalesHistory() {
        try {
            salesHistory = controller.searchSales(invoiceSearchField.getText());
            historyModel.setRowCount(0);
            for (Sale s : salesHistory) {
                historyModel.addRow(new Object[]{
                        s.getId(),
                        s.getInvoiceNumber(),
                        s.getCustomerName(),
                        UiHelpers.formatMoney(s.getTotalAmount()),
                        s.getSoldByName(),
                        UiHelpers.formatDateTime(s.getSaleDate())
                });
            }
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void handleAddToCart() {
        Product product = (Product) productCombo.getSelectedItem();
        if (product == null) {
            UiHelpers.showError(this, "No product available. Please add products first.");
            return;
        }
        try {
            int qty = ValidationUtil.parsePositiveInt(qtyField.getText(), "Quantity");
            int existingInCart = cartItems.stream()
                    .filter(i -> i.getProductId() == product.getId())
                    .mapToInt(SaleItem::getQuantity)
                    .sum();
            if (existingInCart + qty > product.getQuantity()) {
                UiHelpers.showError(this, String.format(
                        "Insufficient stock for %s. Available: %d, in cart: %d, requested: %d.",
                        product.getName(), product.getQuantity(), existingInCart, qty));
                return;
            }

            SaleItem existingItem = cartItems.stream()
                    .filter(i -> i.getProductId() == product.getId())
                    .findFirst()
                    .orElse(null);

            if (existingItem != null) {
                existingItem.setQuantity(existingItem.getQuantity() + qty);
            } else {
                cartItems.add(new SaleItem(
                        product.getId(), product.getName(), product.getSku(), qty, product.getSellingPrice()));
            }
            qtyField.setText("1");
            refreshCartTable();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void handleRemoveFromCart() {
        int row = cartTable.getSelectedRow();
        if (row < 0 || row >= cartItems.size()) {
            UiHelpers.showError(this, "Select an item in the cart to remove.");
            return;
        }
        cartItems.remove(row);
        refreshCartTable();
    }

    private void refreshCartTable() {
        cartModel.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        for (SaleItem item : cartItems) {
            total = total.add(item.getSubtotal());
            cartModel.addRow(new Object[]{
                    item.getProductSku(),
                    item.getProductName(),
                    UiHelpers.formatMoney(item.getUnitPrice()),
                    item.getQuantity(),
                    UiHelpers.formatMoney(item.getSubtotal())
            });
        }
        totalLabel.setText("Total: " + UiHelpers.formatMoney(total));
    }

    private void clearCart() {
        cartItems.clear();
        refreshCartTable();
    }

    private void handleCompleteSale() {
        if (cartItems.isEmpty()) {
            UiHelpers.showError(this, "Cart is empty. Add products before completing a sale.");
            return;
        }
        try {
            Sale created = controller.createSale(customerField.getText(), cartItems);
            UiHelpers.showSuccess(this,
                    "Sale completed!\nInvoice: " + created.getInvoiceNumber()
                            + "\nTotal: " + UiHelpers.formatMoney(created.getTotalAmount()));
            clearCart();
            customerField.setText("Walk-in Customer");
            refreshData();
            mainFrame.updateLowStockBadge();
            displaySaleInvoice(created);
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void showSelectedInvoiceDetails() {
        int row = historyTable.getSelectedRow();
        if (row < 0 || row >= salesHistory.size()) {
            return;
        }
        Sale selected = salesHistory.get(row);
        try {
            controller.getSaleDetails(selected.getId()).ifPresent(this::displaySaleInvoice);
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void displaySaleInvoice(Sale sale) {
        invoiceHeaderLabel.setText(String.format(
                "Invoice: %s  |  Customer: %s  |  Total: %s  |  Date: %s",
                sale.getInvoiceNumber(),
                sale.getCustomerName(),
                UiHelpers.formatMoney(sale.getTotalAmount()),
                UiHelpers.formatDateTime(sale.getSaleDate())));
        invoiceItemsModel.setRowCount(0);
        for (SaleItem item : sale.getItems()) {
            invoiceItemsModel.addRow(new Object[]{
                    item.getProductSku(),
                    item.getProductName(),
                    UiHelpers.formatMoney(item.getUnitPrice()),
                    item.getQuantity(),
                    UiHelpers.formatMoney(item.getSubtotal())
            });
        }
    }
}
