package com.inventory.view;

import com.inventory.controller.InventoryController;
import com.inventory.model.Category;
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
 * Category Management view supporting add, edit, safe delete, and search.
 */
public class CategoryPanel extends JPanel implements UiHelpers.RefreshablePanel {

    private final InventoryController controller;
    private final MainFrame mainFrame;

    private JTextField searchField;
    private JTextField nameField;
    private JTextField descField;
    private DefaultTableModel tableModel;
    private JTable table;
    private List<Category> categories = new ArrayList<>();
    private Integer selectedCategoryId;

    public CategoryPanel(InventoryController controller, MainFrame mainFrame) {
        this.controller = controller;
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeManager.BG_APP);
        initComponents();
    }

    private void initComponents() {
        // Form Card
        JPanel formCard = ThemeManager.createCardPanel();
        formCard.setLayout(new BorderLayout(0, 10));
        formCard.add(ThemeManager.createSectionTitle("Category Details"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        nameField = new JTextField(24);
        descField = new JTextField(32);
        UiHelpers.addFormField(form, 0, "Category Name*", nameField);
        UiHelpers.addFormField(form, 1, "Description", descField);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        btnRow.setOpaque(false);

        JButton addBtn = ThemeManager.createPrimaryButton("Add Category");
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
        searchBar.add(ThemeManager.createSectionTitle("All Categories"), BorderLayout.WEST);

        JPanel searchControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchControls.setOpaque(false);
        searchField = new JTextField(18);
        JButton searchBtn = ThemeManager.createNavyButton("Search");
        searchBtn.addActionListener(e -> loadCategories());
        JButton resetBtn = ThemeManager.createSecondaryButton("Reset");
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            loadCategories();
        });
        searchControls.add(new JLabel("Filter:"));
        searchControls.add(searchField);
        searchControls.add(searchBtn);
        searchControls.add(resetBtn);
        searchBar.add(searchControls, BorderLayout.EAST);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Category Name", "Description", "Products Count", "Created At"}, 0) {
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
        loadCategories();
    }

    private void loadCategories() {
        try {
            categories = controller.listCategories(searchField.getText());
            tableModel.setRowCount(0);
            for (Category c : categories) {
                tableModel.addRow(new Object[]{
                        c.getId(),
                        c.getName(),
                        c.getDescription(),
                        c.getProductCount(),
                        UiHelpers.formatDateTime(c.getCreatedAt())
                });
            }
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void populateFormFromSelection() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < categories.size()) {
            Category c = categories.get(row);
            selectedCategoryId = c.getId();
            nameField.setText(c.getName());
            descField.setText(c.getDescription() != null ? c.getDescription() : "");
        }
    }

    private void handleCreate() {
        try {
            controller.createCategory(nameField.getText(), descField.getText());
            UiHelpers.showSuccess(this, "Category created successfully.");
            clearForm();
            loadCategories();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void handleUpdate() {
        if (selectedCategoryId == null) {
            UiHelpers.showError(this, "Please select a category from the table to update.");
            return;
        }
        try {
            controller.updateCategory(selectedCategoryId, nameField.getText(), descField.getText());
            UiHelpers.showSuccess(this, "Category updated successfully.");
            clearForm();
            loadCategories();
            mainFrame.updateLowStockBadge();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void handleDelete() {
        if (selectedCategoryId == null) {
            UiHelpers.showError(this, "Please select a category from the table to delete.");
            return;
        }
        if (!UiHelpers.confirm(this, "Delete selected category?", "Confirm Delete")) {
            return;
        }
        try {
            controller.deleteCategory(selectedCategoryId);
            UiHelpers.showSuccess(this, "Category deleted successfully.");
            clearForm();
            loadCategories();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void clearForm() {
        selectedCategoryId = null;
        nameField.setText("");
        descField.setText("");
        table.clearSelection();
    }
}
