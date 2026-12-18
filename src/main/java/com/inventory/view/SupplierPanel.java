package com.inventory.view;

import com.inventory.controller.InventoryController;
import com.inventory.model.Supplier;
import com.inventory.util.ThemeManager;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Supplier Management view supporting add, edit, safe delete, validation, and search.
 */
public class SupplierPanel extends JPanel implements UiHelpers.RefreshablePanel {

    private final InventoryController controller;
    private final MainFrame mainFrame;

    private JTextField searchField;
    private JTextField nameField;
    private JTextField phoneField;
    private JTextField emailField;
    private JTextField addressField;
    private DefaultTableModel tableModel;
    private JTable table;
    private List<Supplier> suppliers = new ArrayList<>();
    private Integer selectedSupplierId;

    public SupplierPanel(InventoryController controller, MainFrame mainFrame) {
        this.controller = controller;
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeManager.BG_APP);
        initComponents();
    }

    private void initComponents() {
        JPanel formCard = ThemeManager.createCardPanel();
        formCard.setLayout(new BorderLayout(0, 10));
        formCard.add(ThemeManager.createSectionTitle("Supplier Details"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        nameField = new JTextField(24);
        phoneField = new JTextField(24);
        emailField = new JTextField(24);
        addressField = new JTextField(32);

        UiHelpers.addFormField(form, 0, "Supplier Name*", nameField);
        UiHelpers.addFormField(form, 1, "Phone*", phoneField);
        UiHelpers.addFormField(form, 2, "Email*", emailField);
        UiHelpers.addFormField(form, 3, "Address*", addressField);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnRow.setOpaque(false);

        JButton addBtn = ThemeManager.createPrimaryButton("Add Supplier");
        addBtn.addActionListener(e -> handleCreate());

        JButton updateBtn = ThemeManager.createNavyButton("Update Selected");
        updateBtn.addActionListener(e -> handleUpdate());

        JButton deleteBtn = ThemeManager.createDangerButton("Delete Selected");
        deleteBtn.addActionListener(e -> handleDelete());

        JButton clearBtn = ThemeManager.createSecondaryButton("Clear Form");
        clearBtn.addActionListener(e -> clearForm());

        btnRow.add(addBtn);
        btnRow.add(updateBtn);
        btnRow.add(deleteBtn);
        btnRow.add(clearBtn);

        formCard.add(form, BorderLayout.CENTER);
        formCard.add(btnRow, BorderLayout.SOUTH);

        // Table Card
        JPanel tableCard = ThemeManager.createCardPanel();
        tableCard.setLayout(new BorderLayout(0, 10));

        JPanel searchBar = new JPanel(new BorderLayout());
        searchBar.setOpaque(false);
        searchBar.add(ThemeManager.createSectionTitle("Registered Suppliers"), BorderLayout.WEST);

        JPanel searchControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchControls.setOpaque(false);
        searchField = new JTextField(18);
        JButton searchBtn = ThemeManager.createNavyButton("Search");
        searchBtn.addActionListener(e -> loadSuppliers());
        JButton resetBtn = ThemeManager.createSecondaryButton("Reset");
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            loadSuppliers();
        });
        searchControls.add(new JLabel("Filter:"));
        searchControls.add(searchField);
        searchControls.add(searchBtn);
        searchControls.add(resetBtn);
        searchBar.add(searchControls, BorderLayout.EAST);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Supplier Name", "Phone", "Email", "Address", "Products"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        table = new JTable(tableModel);
        ThemeManager.styleTable(table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelection();
            }
        });

        tableCard.add(searchBar, BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        add(formCard, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        loadSuppliers();
    }

    private void loadSuppliers() {
        try {
            suppliers = controller.listSuppliers(searchField.getText());
            tableModel.setRowCount(0);
            for (Supplier s : suppliers) {
                tableModel.addRow(new Object[]{
                        s.getId(),
                        s.getName(),
                        s.getPhone(),
                        s.getEmail(),
                        s.getAddress(),
                        s.getProductCount()
                });
            }
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void populateFormFromSelection() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < suppliers.size()) {
            Supplier s = suppliers.get(row);
            selectedSupplierId = s.getId();
            nameField.setText(s.getName());
            phoneField.setText(s.getPhone());
            emailField.setText(s.getEmail());
            addressField.setText(s.getAddress());
        }
    }

    private void handleCreate() {
        try {
            controller.createSupplier(nameField.getText(), phoneField.getText(),
                    emailField.getText(), addressField.getText());
            UiHelpers.showSuccess(this, "Supplier added successfully.");
            clearForm();
            loadSuppliers();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void handleUpdate() {
        if (selectedSupplierId == null) {
            UiHelpers.showError(this, "Please select a supplier to update.");
            return;
        }
        try {
            controller.updateSupplier(selectedSupplierId, nameField.getText(), phoneField.getText(),
                    emailField.getText(), addressField.getText());
            UiHelpers.showSuccess(this, "Supplier updated successfully.");
            clearForm();
            loadSuppliers();
            mainFrame.updateLowStockBadge();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void handleDelete() {
        if (selectedSupplierId == null) {
            UiHelpers.showError(this, "Please select a supplier to delete.");
            return;
        }
        if (!UiHelpers.confirm(this, "Delete selected supplier?", "Confirm Delete")) {
            return;
        }
        try {
            controller.deleteSupplier(selectedSupplierId);
            UiHelpers.showSuccess(this, "Supplier deleted successfully.");
            clearForm();
            loadSuppliers();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void clearForm() {
        selectedSupplierId = null;
        nameField.setText("");
        phoneField.setText("");
        emailField.setText("");
        addressField.setText("");
        table.clearSelection();
    }
}
