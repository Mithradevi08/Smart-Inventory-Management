package com.inventory.controller;

import com.inventory.config.ConnectionFactory;
import com.inventory.dao.CategoryDao;
import com.inventory.dao.DashboardDao;
import com.inventory.dao.ProductDao;
import com.inventory.dao.SaleDao;
import com.inventory.dao.StockTransactionDao;
import com.inventory.dao.SupplierDao;
import com.inventory.dao.UserDao;
import com.inventory.model.Category;
import com.inventory.model.DashboardStats;
import com.inventory.model.Product;
import com.inventory.model.ReportData;
import com.inventory.model.Sale;
import com.inventory.model.SaleItem;
import com.inventory.model.StockTransaction;
import com.inventory.model.Supplier;
import com.inventory.service.AuthService;
import com.inventory.service.CategoryService;
import com.inventory.service.DashboardService;
import com.inventory.service.ProductService;
import com.inventory.service.ReportService;
import com.inventory.service.SaleService;
import com.inventory.service.StockService;
import com.inventory.service.SupplierService;
import com.inventory.util.CsvExporter;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Application controller wiring DAOs and services for all inventory management modules.
 */
public class InventoryController {

    private final AuthController authController;
    private final DashboardService dashboardService;
    private final CategoryService categoryService;
    private final SupplierService supplierService;
    private final ProductService productService;
    private final StockService stockService;
    private final SaleService saleService;
    private final ReportService reportService;

    public InventoryController(ConnectionFactory connectionFactory) {
        UserDao userDao = new UserDao(connectionFactory);
        CategoryDao categoryDao = new CategoryDao(connectionFactory);
        SupplierDao supplierDao = new SupplierDao(connectionFactory);
        ProductDao productDao = new ProductDao(connectionFactory);
        StockTransactionDao stockTransactionDao = new StockTransactionDao(connectionFactory);
        SaleDao saleDao = new SaleDao(connectionFactory);
        DashboardDao dashboardDao = new DashboardDao(connectionFactory, productDao, saleDao, stockTransactionDao);

        AuthService authService = new AuthService(userDao);
        this.authController = new AuthController(authService);
        this.dashboardService = new DashboardService(dashboardDao);
        this.categoryService = new CategoryService(categoryDao);
        this.supplierService = new SupplierService(supplierDao);
        this.productService = new ProductService(productDao);
        this.stockService = new StockService(stockTransactionDao);
        this.saleService = new SaleService(saleDao);
        this.reportService = new ReportService(productService, saleService, stockService, supplierService);
    }

    public AuthController getAuthController() {
        return authController;
    }

    // Dashboard
    public DashboardStats getDashboardStats() {
        return dashboardService.getStats();
    }

    // Categories
    public List<Category> listCategories(String search) {
        return categoryService.listCategories(search);
    }

    public Category createCategory(String name, String description) {
        return categoryService.createCategory(name, description);
    }

    public Category updateCategory(int id, String name, String description) {
        return categoryService.updateCategory(id, name, description);
    }

    public void deleteCategory(int id) {
        categoryService.deleteCategory(id);
    }

    // Suppliers
    public List<Supplier> listSuppliers(String search) {
        return supplierService.listSuppliers(search);
    }

    public Supplier createSupplier(String name, String phone, String email, String address) {
        return supplierService.createSupplier(name, phone, email, address);
    }

    public Supplier updateSupplier(int id, String name, String phone, String email, String address) {
        return supplierService.updateSupplier(id, name, phone, email, address);
    }

    public void deleteSupplier(int id) {
        supplierService.deleteSupplier(id);
    }

    // Products
    public List<Product> searchProducts(String keyword, Integer categoryId, Integer supplierId, boolean lowStockOnly) {
        return productService.searchProducts(keyword, categoryId, supplierId, lowStockOnly);
    }

    public List<Product> getLowStockProducts() {
        return productService.getLowStockProducts();
    }

    public Optional<Product> getProductById(int id) {
        return productService.getById(id);
    }

    public Product createProduct(String name, String sku, int categoryId, int supplierId,
                                 BigDecimal purchasePrice, BigDecimal sellingPrice,
                                 int quantity, int minStockLevel) {
        return productService.createProduct(name, sku, categoryId, supplierId,
                purchasePrice, sellingPrice, quantity, minStockLevel);
    }

    public Product updateProduct(int id, String name, String sku, int categoryId, int supplierId,
                                 BigDecimal purchasePrice, BigDecimal sellingPrice,
                                 int quantity, int minStockLevel) {
        return productService.updateProduct(id, name, sku, categoryId, supplierId,
                purchasePrice, sellingPrice, quantity, minStockLevel);
    }

    public void deleteProduct(int id) {
        productService.deleteProduct(id);
    }

    // Stock IN / OUT
    public StockTransaction recordStockMovement(int productId, StockTransaction.TransactionType type,
                                                int quantity, String description) {
        return stockService.recordStock(productId, type, quantity, description);
    }

    public List<StockTransaction> listStockTransactions(String search, StockTransaction.TransactionType typeFilter) {
        return stockService.listTransactions(search, typeFilter);
    }

    // Sales
    public Sale createSale(String customerName, List<SaleItem> cartItems) {
        return saleService.createSale(customerName, cartItems);
    }

    public List<Sale> searchSales(String invoiceSearch) {
        return saleService.searchSales(invoiceSearch);
    }

    public Optional<Sale> getSaleDetails(int saleId) {
        return saleService.getSaleDetails(saleId);
    }

    // Reports
    public ReportData generateReport(ReportService.ReportType type) {
        return reportService.generate(type);
    }

    public void exportReportToCsv(ReportData report, Path destination) throws IOException {
        CsvExporter.exportReport(report, destination);
    }
}
