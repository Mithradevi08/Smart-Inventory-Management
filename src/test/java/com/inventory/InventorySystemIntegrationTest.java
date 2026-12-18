package com.inventory;

import com.inventory.config.ConnectionFactory;
import com.inventory.config.DatabaseInitializer;
import com.inventory.controller.InventoryController;
import com.inventory.model.Category;
import com.inventory.model.DashboardStats;
import com.inventory.model.Product;
import com.inventory.model.ReportData;
import com.inventory.model.Sale;
import com.inventory.model.SaleItem;
import com.inventory.model.StockTransaction;
import com.inventory.model.Supplier;
import com.inventory.model.User;
import com.inventory.service.ReportService;
import com.inventory.util.SessionManager;
import com.inventory.util.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InventorySystemIntegrationTest {

    private InventoryController controller;

    @BeforeEach
    void setUp() throws Exception {
        SessionManager.logout();
        String dbName = "inv_test_" + UUID.randomUUID().toString().replace("-", "");
        String url = "jdbc:h2:mem:" + dbName + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        ConnectionFactory factory = () -> DriverManager.getConnection(url, "sa", "");

        try (Connection conn = factory.getConnection()) {
            DatabaseInitializer.initializeSchema(conn);
            DatabaseInitializer.ensureDefaultAdmin(conn);
        }

        controller = new InventoryController(factory);
    }

    @AfterEach
    void tearDown() {
        SessionManager.logout();
    }

    @Test
    void enforcesAuthenticationAndSupportsRegistration() {
        assertThrows(ValidationException.class, () -> controller.listCategories(null));

        User admin = controller.getAuthController().login(
                DatabaseInitializer.DEFAULT_ADMIN_USERNAME,
                DatabaseInitializer.DEFAULT_ADMIN_PASSWORD);
        assertEquals(User.Role.ADMIN, admin.getRole());

        controller.getAuthController().logout();
        assertFalse(SessionManager.isLoggedIn());

        User staff = controller.getAuthController().register(
                "staff1", "Jane Staff", "jane@example.com", "Pass@123", "Pass@123", User.Role.STAFF);
        assertTrue(staff.getId() > 0);

        User loggedStaff = controller.getAuthController().login("staff1", "Pass@123");
        assertEquals(User.Role.STAFF, loggedStaff.getRole());
    }

    @Test
    void fullInventoryStockSalesAndReportsWorkflow(@TempDir Path tempDir) throws Exception {
        controller.getAuthController().login(
                DatabaseInitializer.DEFAULT_ADMIN_USERNAME,
                DatabaseInitializer.DEFAULT_ADMIN_PASSWORD);

        // Categories & Suppliers
        Category electronics = controller.createCategory("Electronics", "Devices and accessories");
        Supplier acme = controller.createSupplier("Acme Supply", "+1-555-0100", "sales@acme.com", "100 Main St");

        // Products & duplicate SKU prevention
        Product laptop = controller.createProduct(
                "Pro Laptop", "LAP-100", electronics.getId(), acme.getId(),
                new BigDecimal("600.00"), new BigDecimal("850.00"), 12, 5);
        assertThrows(ValidationException.class, () -> controller.createProduct(
                "Dup Laptop", "lap-100", electronics.getId(), acme.getId(),
                new BigDecimal("500.00"), new BigDecimal("700.00"), 4, 2));

        // Safe delete blocks deleting linked category/supplier/product after tx
        assertThrows(ValidationException.class, () -> controller.deleteCategory(electronics.getId()));
        assertThrows(ValidationException.class, () -> controller.deleteSupplier(acme.getId()));

        // Stock IN & OUT + negative stock prevention
        controller.recordStockMovement(laptop.getId(), StockTransaction.TransactionType.IN, 3, "Restock");
        assertEquals(15, controller.getProductById(laptop.getId()).orElseThrow().getQuantity());

        assertThrows(ValidationException.class, () ->
                controller.recordStockMovement(laptop.getId(), StockTransaction.TransactionType.OUT, 20, "Too much"));
        assertEquals(15, controller.getProductById(laptop.getId()).orElseThrow().getQuantity());

        // Sale creation + automatic stock deduction + low-stock trigger
        Sale sale = controller.createSale("Alice Buyer", List.of(
                new SaleItem(laptop.getId(), laptop.getName(), laptop.getSku(), 11, laptop.getSellingPrice())
        ));
        assertNotNull(sale.getInvoiceNumber());
        assertEquals(0, new BigDecimal("9350.00").compareTo(sale.getTotalAmount()));
        assertEquals(4, controller.getProductById(laptop.getId()).orElseThrow().getQuantity());
        assertEquals(1, controller.getLowStockProducts().size());

        // Failed sale must NOT deduct stock
        assertThrows(ValidationException.class, () -> controller.createSale("Bob Buyer", List.of(
                new SaleItem(laptop.getId(), laptop.getName(), laptop.getSku(), 10, laptop.getSellingPrice())
        )));
        assertEquals(4, controller.getProductById(laptop.getId()).orElseThrow().getQuantity());

        // Search & Filter
        assertEquals(1, controller.searchProducts("LAP-100", electronics.getId(), acme.getId(), true).size());
        assertEquals(1, controller.searchSales(sale.getInvoiceNumber()).size());
        assertEquals(1, controller.getSaleDetails(sale.getId()).orElseThrow().getItems().size());

        // Dashboard live stats
        DashboardStats stats = controller.getDashboardStats();
        assertEquals(1, stats.getTotalProducts());
        assertEquals(1, stats.getTotalCategories());
        assertEquals(1, stats.getTotalSuppliers());
        assertEquals(4, stats.getTotalStockQuantity());
        assertEquals(1, stats.getTotalSalesCount());
        assertEquals(1, stats.getLowStockCount());

        // Reports & CSV export
        for (ReportService.ReportType type : ReportService.ReportType.values()) {
            ReportData report = controller.generateReport(type);
            assertFalse(report.getHeaders().isEmpty());
            assertFalse(report.getTotals().isEmpty());
        }

        Path csvFile = tempDir.resolve("inventory_report.csv");
        controller.exportReportToCsv(controller.generateReport(ReportService.ReportType.INVENTORY), csvFile);
        String csvContent = Files.readString(csvFile);
        assertTrue(csvContent.contains("LAP-100"));
        assertTrue(csvContent.contains("Summary Totals"));
    }
}
