package com.inventory.view;

import com.inventory.controller.InventoryController;
import com.inventory.model.User;
import com.inventory.util.SessionManager;
import com.inventory.util.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main application window with Navy sidebar navigation, header bar, and CardLayout workspace.
 */
public class MainFrame extends JFrame {

    public static final String CARD_DASHBOARD = "DASHBOARD";
    public static final String CARD_PRODUCTS = "PRODUCTS";
    public static final String CARD_CATEGORIES = "CATEGORIES";
    public static final String CARD_SUPPLIERS = "SUPPLIERS";
    public static final String CARD_STOCK = "STOCK";
    public static final String CARD_LOW_STOCK = "LOW_STOCK";
    public static final String CARD_SALES = "SALES";
    public static final String CARD_REPORTS = "REPORTS";

    private final InventoryController controller;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, JPanel> panels = new LinkedHashMap<>();

    private JLabel headerTitleLabel;
    private JLabel lowStockHeaderPill;
    private JButton lowStockNavBtn;
    private String activeCard = CARD_DASHBOARD;

    public MainFrame(InventoryController controller) {
        this.controller = controller;
        SessionManager.requireAuthenticated();

        setTitle("Smart Inventory Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1220, 760));
        setPreferredSize(new Dimension(1340, 820));
        setLocationRelativeTo(null);

        initLayout();
        navigateTo(CARD_DASHBOARD);
    }

    private void initLayout() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemeManager.BG_APP);

        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel rightSide = new JPanel(new BorderLayout());
        rightSide.setBackground(ThemeManager.BG_APP);
        rightSide.add(buildHeaderBar(), BorderLayout.NORTH);

        contentArea.setBackground(ThemeManager.BG_APP);
        contentArea.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        registerPanels();
        rightSide.add(contentArea, BorderLayout.CENTER);

        root.add(rightSide, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(245, 0));
        sidebar.setBackground(ThemeManager.NAVY_DARK);
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 20, 14));

        // Top Brand + User Card
        JPanel topBlock = new JPanel();
        topBlock.setOpaque(false);
        topBlock.setLayout(new BoxLayout(topBlock, BoxLayout.Y_AXIS));

        JLabel logo = new JLabel("SmartInventory");
        logo.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 21));
        logo.setForeground(Color.WHITE);

        JLabel sub = new JLabel("Business Inventory Suite");
        sub.setFont(ThemeManager.FONT_SMALL);
        sub.setForeground(new Color(244, 143, 177));

        User currentUser = SessionManager.getCurrentUser();
        JPanel userBox = new JPanel();
        userBox.setLayout(new BoxLayout(userBox, BoxLayout.Y_AXIS));
        userBox.setBackground(ThemeManager.NAVY);
        userBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(51, 75, 122), 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)
        ));
        userBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        JLabel userNameLbl = new JLabel(currentUser.getFullName());
        userNameLbl.setFont(ThemeManager.FONT_BODY_BOLD);
        userNameLbl.setForeground(Color.WHITE);
        JLabel roleLbl = new JLabel("@" + currentUser.getUsername() + " • " + currentUser.getRole());
        roleLbl.setFont(ThemeManager.FONT_SMALL);
        roleLbl.setForeground(new Color(203, 213, 225));
        userBox.add(userNameLbl);
        userBox.add(Box.createVerticalStrut(2));
        userBox.add(roleLbl);

        topBlock.add(logo);
        topBlock.add(Box.createVerticalStrut(2));
        topBlock.add(sub);
        topBlock.add(Box.createVerticalStrut(16));
        topBlock.add(userBox);
        topBlock.add(Box.createVerticalStrut(18));

        // Navigation Items
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));

        addNavButton(navList, CARD_DASHBOARD, "Dashboard");
        addNavButton(navList, CARD_PRODUCTS, "Products");
        addNavButton(navList, CARD_CATEGORIES, "Categories");
        addNavButton(navList, CARD_SUPPLIERS, "Suppliers");
        addNavButton(navList, CARD_STOCK, "Stock In / Out");
        lowStockNavBtn = addNavButton(navList, CARD_LOW_STOCK, "Low Stock Alerts");
        addNavButton(navList, CARD_SALES, "Sales & Billing");
        addNavButton(navList, CARD_REPORTS, "Reports & Export");

        topBlock.add(navList);
        sidebar.add(topBlock, BorderLayout.NORTH);

        // Logout Button
        JButton logoutBtn = ThemeManager.createDangerButton("Logout");
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        logoutBtn.addActionListener(e -> handleLogout());
        sidebar.add(logoutBtn, BorderLayout.SOUTH);

        return sidebar;
    }

    private JButton addNavButton(JPanel parent, String cardKey, String label) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(ThemeManager.FONT_BODY_BOLD);
        btn.setForeground(new Color(226, 232, 240));
        btn.setBackground(ThemeManager.NAVY_DARK);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> navigateTo(cardKey));
        navButtons.put(cardKey, btn);
        parent.add(btn);
        parent.add(Box.createVerticalStrut(4));
        return btn;
    }

    private JPanel buildHeaderBar() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(ThemeManager.BG_WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeManager.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(14, 22, 14, 22)
        ));

        headerTitleLabel = new JLabel("Dashboard");
        headerTitleLabel.setFont(ThemeManager.FONT_TITLE);
        headerTitleLabel.setForeground(ThemeManager.NAVY_DARK);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightControls.setOpaque(false);

        lowStockHeaderPill = new JLabel("Low Stock: 0");
        lowStockHeaderPill.setFont(ThemeManager.FONT_SMALL);
        lowStockHeaderPill.setOpaque(true);
        lowStockHeaderPill.setBackground(ThemeManager.PINK_SOFT);
        lowStockHeaderPill.setForeground(ThemeManager.PINK_HOVER);
        lowStockHeaderPill.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        lowStockHeaderPill.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lowStockHeaderPill.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                navigateTo(CARD_LOW_STOCK);
            }
        });

        JButton refreshBtn = ThemeManager.createSecondaryButton("Refresh Data");
        refreshBtn.addActionListener(e -> refreshCurrentPanel());

        rightControls.add(lowStockHeaderPill);
        rightControls.add(refreshBtn);

        header.add(headerTitleLabel, BorderLayout.WEST);
        header.add(rightControls, BorderLayout.EAST);
        return header;
    }

    private void registerPanels() {
        addCard(CARD_DASHBOARD, new DashboardPanel(controller, this));
        addCard(CARD_PRODUCTS, new ProductPanel(controller, this));
        addCard(CARD_CATEGORIES, new CategoryPanel(controller, this));
        addCard(CARD_SUPPLIERS, new SupplierPanel(controller, this));
        addCard(CARD_STOCK, new StockPanel(controller, this));
        addCard(CARD_LOW_STOCK, new LowStockPanel(controller, this));
        addCard(CARD_SALES, new SalesPanel(controller, this));
        addCard(CARD_REPORTS, new ReportPanel(controller));
    }

    private void addCard(String key, JPanel panel) {
        panels.put(key, panel);
        contentArea.add(panel, key);
    }

    public void navigateTo(String cardKey) {
        activeCard = cardKey;
        cardLayout.show(contentArea, cardKey);
        headerTitleLabel.setText(getTitleForCard(cardKey));

        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean isActive = entry.getKey().equals(cardKey);
            JButton btn = entry.getValue();
            btn.setBackground(isActive ? ThemeManager.PINK_PRIMARY : ThemeManager.NAVY_DARK);
            btn.setForeground(isActive ? Color.WHITE : new Color(226, 232, 240));
        }

        refreshCurrentPanel();
    }

    public void refreshCurrentPanel() {
        JPanel panel = panels.get(activeCard);
        if (panel instanceof UiHelpers.RefreshablePanel refreshable) {
            refreshable.refreshData();
        }
        updateLowStockBadge();
    }

    public void updateLowStockBadge() {
        try {
            int count = controller.getLowStockProducts().size();
            lowStockHeaderPill.setText("Low Stock Alerts: " + count);
            lowStockHeaderPill.setBackground(count > 0 ? ThemeManager.PINK_SOFT : ThemeManager.SUCCESS_BG);
            lowStockHeaderPill.setForeground(count > 0 ? ThemeManager.PINK_HOVER : ThemeManager.SUCCESS_GREEN);
            lowStockNavBtn.setText(count > 0 ? "Low Stock Alerts (" + count + ")" : "Low Stock Alerts");
        } catch (Exception ignored) {
            // Avoid interrupting UI navigation if connection drops temporarily.
        }
    }

    private String getTitleForCard(String cardKey) {
        return switch (cardKey) {
            case CARD_DASHBOARD -> "Dashboard Overview";
            case CARD_PRODUCTS -> "Product Management";
            case CARD_CATEGORIES -> "Category Management";
            case CARD_SUPPLIERS -> "Supplier Management";
            case CARD_STOCK -> "Stock In / Stock Out";
            case CARD_LOW_STOCK -> "Low Stock Alerts";
            case CARD_SALES -> "Sales & Invoice Billing";
            case CARD_REPORTS -> "Reports & CSV Export";
            default -> "Smart Inventory";
        };
    }

    private void handleLogout() {
        if (UiHelpers.confirm(this, "Are you sure you want to log out?", "Confirm Logout")) {
            controller.getAuthController().logout();
            dispose();
            new LoginFrame(controller).setVisible(true);
        }
    }
}
