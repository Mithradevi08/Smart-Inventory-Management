package com.inventory.view;

import com.inventory.config.DatabaseInitializer;
import com.inventory.controller.InventoryController;
import com.inventory.model.User;
import com.inventory.util.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/**
 * Modern split-panel Login and User Registration window.
 */
public class LoginFrame extends JFrame {

    private final InventoryController controller;

    private JTextField loginUsernameField;
    private JPasswordField loginPasswordField;

    private JTextField regUsernameField;
    private JTextField regFullNameField;
    private JTextField regEmailField;
    private JPasswordField regPasswordField;
    private JPasswordField regConfirmField;
    private JComboBox<User.Role> regRoleCombo;

    public LoginFrame(InventoryController controller) {
        this.controller = controller;
        setTitle("Smart Inventory Management System - Sign In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new GridLayout(1, 2));

        // Left Navy Branding Panel
        JPanel brandPanel = new JPanel(new BorderLayout());
        brandPanel.setBackground(ThemeManager.NAVY_DARK);
        brandPanel.setBorder(BorderFactory.createEmptyBorder(44, 40, 44, 40));

        JPanel brandCenter = new JPanel();
        brandCenter.setOpaque(false);
        brandCenter.setLayout(new BoxLayout(brandCenter, BoxLayout.Y_AXIS));

        JLabel badge = new JLabel("  INVENTORY SUITE  ");
        badge.setOpaque(true);
        badge.setBackground(ThemeManager.PINK_PRIMARY);
        badge.setForeground(Color.WHITE);
        badge.setFont(ThemeManager.FONT_SMALL);
        badge.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        JLabel title = new JLabel("<html>Smart Inventory<br>Management System</html>");
        title.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 30));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("<html>Real-time stock control, supplier tracking,<br>"
                + "POS billing & automated low-stock alerts<br>powered by Java Swing & MySQL 8.0.</html>");
        subtitle.setFont(ThemeManager.FONT_BODY);
        subtitle.setForeground(new Color(203, 213, 225));

        JPanel infoBox = new JPanel();
        infoBox.setLayout(new BoxLayout(infoBox, BoxLayout.Y_AXIS));
        infoBox.setBackground(ThemeManager.NAVY);
        infoBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeManager.PINK_PRIMARY, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));
        JLabel adminHdr = new JLabel("Default Administrator Credentials");
        adminHdr.setFont(ThemeManager.FONT_BODY_BOLD);
        adminHdr.setForeground(Color.WHITE);
        JLabel adminCreds = new JLabel("Username: " + DatabaseInitializer.DEFAULT_ADMIN_USERNAME
                + "   |   Password: " + DatabaseInitializer.DEFAULT_ADMIN_PASSWORD);
        adminCreds.setFont(ThemeManager.FONT_SMALL);
        adminCreds.setForeground(new Color(252, 228, 236));
        infoBox.add(adminHdr);
        infoBox.add(Box.createVerticalStrut(4));
        infoBox.add(adminCreds);

        brandCenter.add(badge);
        brandCenter.add(Box.createVerticalStrut(18));
        brandCenter.add(title);
        brandCenter.add(Box.createVerticalStrut(14));
        brandCenter.add(subtitle);
        brandCenter.add(Box.createVerticalGlue());
        brandCenter.add(infoBox);

        brandPanel.add(brandCenter, BorderLayout.CENTER);

        // Right White Auth Panel
        JPanel rightWrapper = new JPanel(new GridBagLayout());
        rightWrapper.setBackground(ThemeManager.BG_APP);
        rightWrapper.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JPanel authCard = new JPanel(new BorderLayout(0, 12));
        authCard.setBackground(ThemeManager.BG_WHITE);
        authCard.setBorder(ThemeManager.createCardBorder());
        authCard.setPreferredSize(new Dimension(380, 440));

        JLabel cardTitle = new JLabel("Welcome Back", SwingConstants.LEFT);
        cardTitle.setFont(ThemeManager.FONT_TITLE);
        cardTitle.setForeground(ThemeManager.NAVY_DARK);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(ThemeManager.FONT_BODY_BOLD);
        tabs.addTab("Sign In", buildLoginTab());
        tabs.addTab("Register Account", buildRegisterTab());

        authCard.add(cardTitle, BorderLayout.NORTH);
        authCard.add(tabs, BorderLayout.CENTER);

        rightWrapper.add(authCard, new GridBagConstraints());

        root.add(brandPanel);
        root.add(rightWrapper);
        setContentPane(root);
    }

    private JPanel buildLoginTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(ThemeManager.BG_WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 8, 8, 8));

        loginUsernameField = new JTextField(18);
        loginPasswordField = new JPasswordField(18);

        UiHelpers.addFormField(panel, 0, "Username", loginUsernameField);
        UiHelpers.addFormField(panel, 1, "Password", loginPasswordField);

        JButton loginBtn = ThemeManager.createPrimaryButton("Sign In to Dashboard");
        loginBtn.addActionListener(e -> handleLogin());

        GridBagConstraints bc = new GridBagConstraints();
        bc.gridx = 0;
        bc.gridy = 2;
        bc.gridwidth = 2;
        bc.fill = GridBagConstraints.HORIZONTAL;
        bc.insets = new Insets(18, 6, 6, 6);
        panel.add(loginBtn, bc);

        getRootPane().setDefaultButton(loginBtn);

        GridBagConstraints spacer = new GridBagConstraints();
        spacer.gridy = 3;
        spacer.weighty = 1.0;
        panel.add(Box.createGlue(), spacer);
        return panel;
    }

    private JPanel buildRegisterTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(ThemeManager.BG_WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 8, 8, 8));

        regUsernameField = new JTextField(16);
        regFullNameField = new JTextField(16);
        regEmailField = new JTextField(16);
        regPasswordField = new JPasswordField(16);
        regConfirmField = new JPasswordField(16);
        regRoleCombo = new JComboBox<>(new User.Role[]{User.Role.STAFF, User.Role.ADMIN});

        UiHelpers.addFormField(panel, 0, "Username", regUsernameField);
        UiHelpers.addFormField(panel, 1, "Full Name", regFullNameField);
        UiHelpers.addFormField(panel, 2, "Email", regEmailField);
        UiHelpers.addFormField(panel, 3, "Password", regPasswordField);
        UiHelpers.addFormField(panel, 4, "Confirm", regConfirmField);
        UiHelpers.addFormField(panel, 5, "Role", regRoleCombo);

        JButton regBtn = ThemeManager.createNavyButton("Create Account");
        regBtn.addActionListener(e -> handleRegister());

        GridBagConstraints bc = new GridBagConstraints();
        bc.gridx = 0;
        bc.gridy = 6;
        bc.gridwidth = 2;
        bc.fill = GridBagConstraints.HORIZONTAL;
        bc.insets = new Insets(12, 6, 4, 6);
        panel.add(regBtn, bc);
        return panel;
    }

    private void handleLogin() {
        try {
            String username = loginUsernameField.getText();
            String password = new String(loginPasswordField.getPassword());
            controller.getAuthController().login(username, password);
            MainFrame mainFrame = new MainFrame(controller);
            mainFrame.setVisible(true);
            dispose();
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }

    private void handleRegister() {
        try {
            String username = regUsernameField.getText();
            String fullName = regFullNameField.getText();
            String email = regEmailField.getText();
            String password = new String(regPasswordField.getPassword());
            String confirm = new String(regConfirmField.getPassword());
            User.Role role = (User.Role) regRoleCombo.getSelectedItem();

            User created = controller.getAuthController()
                    .register(username, fullName, email, password, confirm, role);

            UiHelpers.showSuccess(this,
                    "Account '" + created.getUsername() + "' registered as " + created.getRole()
                            + ". You can now sign in.");

            loginUsernameField.setText(created.getUsername());
            loginPasswordField.setText("");
            regUsernameField.setText("");
            regFullNameField.setText("");
            regEmailField.setText("");
            regPasswordField.setText("");
            regConfirmField.setText("");
        } catch (Exception ex) {
            UiHelpers.showError(this, ex);
        }
    }
}
