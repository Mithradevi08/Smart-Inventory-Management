package com.inventory;

import com.formdev.flatlaf.FlatLightLaf;
import com.inventory.config.DatabaseConfig;
import com.inventory.config.DatabaseInitializer;
import com.inventory.controller.InventoryController;
import com.inventory.view.LoginFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for the Smart Inventory Management System desktop app.
 */
public class Main {

    public static void main(String[] args) {
        configureLookAndFeel();

        DatabaseConfig databaseConfig = new DatabaseConfig();
        try {
            new DatabaseInitializer(databaseConfig).initialize();
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    null,
                    "Unable to initialize database connection:\n" + ex.getMessage()
                            + "\n\nEnsure MySQL 8.0 is running and DB_PASSWORD is set in .env, config.properties, or environment variables.",
                    "Database Connection Error",
                    JOptionPane.ERROR_MESSAGE
            ));
            return;
        }

        InventoryController controller = new InventoryController(databaseConfig);
        SwingUtilities.invokeLater(() -> new LoginFrame(controller).setVisible(true));
    }

    private static void configureLookAndFeel() {
        try {
            FlatLightLaf.setup();
            UIManager.put("Button.arc", 8);
            UIManager.put("Component.arc", 8);
            UIManager.put("TextComponent.arc", 8);
        } catch (Exception ignored) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignoredAgain) {
                // Fall back to default Swing L&F.
            }
        }
    }
}
