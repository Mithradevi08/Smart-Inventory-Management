package com.inventory;

import com.inventory.config.ConnectionFactory;
import com.inventory.config.DatabaseInitializer;
import com.inventory.controller.InventoryController;
import com.inventory.model.Category;
import com.inventory.model.Product;
import com.inventory.model.SaleItem;
import com.inventory.model.StockTransaction;
import com.inventory.model.Supplier;
import com.inventory.util.SessionManager;
import com.inventory.view.LoginFrame;
import com.inventory.view.MainFrame;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SwingUiSmokeTest {

    @AfterEach
    void cleanup() {
        SessionManager.logout();
    }

    @Test
    void loginFrameAndAllMainFramePanelsInstantiateWithoutErrors() throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }

        String dbName = "ui_test_" + UUID.randomUUID().toString().replace("-", "");
        String url = "jdbc:h2:mem:" + dbName + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        ConnectionFactory factory = () -> DriverManager.getConnection(url, "sa", "");
        try (Connection conn = factory.getConnection()) {
            DatabaseInitializer.initializeSchema(conn);
            DatabaseInitializer.ensureDefaultAdmin(conn);
        }

        InventoryController controller = new InventoryController(factory);
        controller.getAuthController().login(
                DatabaseInitializer.DEFAULT_ADMIN_USERNAME,
                DatabaseInitializer.DEFAULT_ADMIN_PASSWORD);

        Category cat = controller.createCategory("Office", "Office equipment");
        Supplier sup = controller.createSupplier("Global Corp", "+1-555-9900", "contact@global.com", "50 Park Ave");
        Product prod = controller.createProduct("Printer", "PRT-01", cat.getId(), sup.getId(),
                new BigDecimal("120.00"), new BigDecimal("199.99"), 6, 5);
        controller.recordStockMovement(prod.getId(), StockTransaction.TransactionType.IN, 2, "Initial check");
        controller.createSale("Test Buyer", List.of(
                new SaleItem(prod.getId(), prod.getName(), prod.getSku(), 4, prod.getSellingPrice())
        ));

        SwingUtilities.invokeAndWait(() -> {
            LoginFrame loginFrame = new LoginFrame(controller);
            assertNotNull(loginFrame);
            loginFrame.dispose();

            MainFrame mainFrame = new MainFrame(controller);
            String[] cards = {
                    MainFrame.CARD_DASHBOARD,
                    MainFrame.CARD_PRODUCTS,
                    MainFrame.CARD_CATEGORIES,
                    MainFrame.CARD_SUPPLIERS,
                    MainFrame.CARD_STOCK,
                    MainFrame.CARD_LOW_STOCK,
                    MainFrame.CARD_SALES,
                    MainFrame.CARD_REPORTS
            };
            for (String card : cards) {
                mainFrame.navigateTo(card);
            }
            mainFrame.dispose();
        });
    }
}
