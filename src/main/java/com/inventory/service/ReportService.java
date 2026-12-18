package com.inventory.service;

import com.inventory.model.Product;
import com.inventory.model.ReportData;
import com.inventory.model.Sale;
import com.inventory.model.StockTransaction;
import com.inventory.model.Supplier;
import com.inventory.util.SessionManager;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Builds structured reports from live database entities with computed totals.
 */
public class ReportService {

    public enum ReportType {
        INVENTORY("Inventory Report"),
        SALES("Sales Report"),
        STOCK_TRANSACTIONS("Stock Transaction Report"),
        LOW_STOCK("Low-Stock Report"),
        SUPPLIERS("Supplier Report");

        private final String displayName;

        ReportType(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ProductService productService;
    private final SaleService saleService;
    private final StockService stockService;
    private final SupplierService supplierService;

    public ReportService(ProductService productService,
                         SaleService saleService,
                         StockService stockService,
                         SupplierService supplierService) {
        this.productService = productService;
        this.saleService = saleService;
        this.stockService = stockService;
        this.supplierService = supplierService;
    }

    public ReportData generate(ReportType type) {
        SessionManager.requireAuthenticated();
        return switch (type) {
            case INVENTORY -> buildInventoryReport();
            case SALES -> buildSalesReport();
            case STOCK_TRANSACTIONS -> buildStockTransactionReport();
            case LOW_STOCK -> buildLowStockReport();
            case SUPPLIERS -> buildSupplierReport();
        };
    }

    private ReportData buildInventoryReport() {
        ReportData report = new ReportData(
                "Inventory Valuation & Stock Report",
                List.of("ID", "SKU", "Product", "Category", "Supplier",
                        "Purchase Price", "Selling Price", "Qty", "Min Level", "Stock Value", "Status"));

        List<Product> products = productService.searchProducts(null, null, null, false);
        long totalUnits = 0;
        BigDecimal totalCostValue = BigDecimal.ZERO;
        BigDecimal totalRetailValue = BigDecimal.ZERO;
        int lowCount = 0;

        for (Product p : products) {
            BigDecimal qtyBd = BigDecimal.valueOf(p.getQuantity());
            BigDecimal costVal = p.getPurchasePrice().multiply(qtyBd);
            BigDecimal retailVal = p.getSellingPrice().multiply(qtyBd);
            totalUnits += p.getQuantity();
            totalCostValue = totalCostValue.add(costVal);
            totalRetailValue = totalRetailValue.add(retailVal);
            if (p.isLowStock()) {
                lowCount++;
            }

            report.addRow(List.of(
                    String.valueOf(p.getId()),
                    p.getSku(),
                    p.getName(),
                    p.getCategoryName(),
                    p.getSupplierName(),
                    formatMoney(p.getPurchasePrice()),
                    formatMoney(p.getSellingPrice()),
                    String.valueOf(p.getQuantity()),
                    String.valueOf(p.getMinStockLevel()),
                    formatMoney(retailVal),
                    p.isLowStock() ? "LOW STOCK" : "OK"
            ));
        }

        report.addTotal("Total Products", String.valueOf(products.size()));
        report.addTotal("Total Units", String.valueOf(totalUnits));
        report.addTotal("Total Purchase Value", "$" + formatMoney(totalCostValue));
        report.addTotal("Total Retail Value", "$" + formatMoney(totalRetailValue));
        report.addTotal("Low-Stock Items", String.valueOf(lowCount));
        return report;
    }

    private ReportData buildSalesReport() {
        ReportData report = new ReportData(
                "Sales Revenue & Invoice Report",
                List.of("Sale ID", "Invoice Number", "Customer", "Sold By", "Sale Date", "Total Amount"));

        List<Sale> sales = saleService.searchSales(null);
        BigDecimal totalRevenue = BigDecimal.ZERO;
        for (Sale s : sales) {
            totalRevenue = totalRevenue.add(s.getTotalAmount());
            report.addRow(List.of(
                    String.valueOf(s.getId()),
                    s.getInvoiceNumber(),
                    s.getCustomerName(),
                    s.getSoldByName() != null ? s.getSoldByName() : "System",
                    s.getSaleDate() != null ? s.getSaleDate().format(DT_FORMAT) : "",
                    formatMoney(s.getTotalAmount())
            ));
        }

        report.addTotal("Total Invoices", String.valueOf(sales.size()));
        report.addTotal("Total Revenue", "$" + formatMoney(totalRevenue));
        return report;
    }

    private ReportData buildStockTransactionReport() {
        ReportData report = new ReportData(
                "Stock Movement Transaction Report",
                List.of("Tx ID", "Date", "SKU", "Product", "Type", "Quantity", "Performed By", "Description"));

        List<StockTransaction> txs = stockService.listTransactions(null, null);
        long totalIn = 0;
        long totalOut = 0;
        for (StockTransaction tx : txs) {
            if (tx.getTransactionType() == StockTransaction.TransactionType.IN) {
                totalIn += tx.getQuantity();
            } else {
                totalOut += tx.getQuantity();
            }
            report.addRow(List.of(
                    String.valueOf(tx.getId()),
                    tx.getTransactionDate() != null ? tx.getTransactionDate().format(DT_FORMAT) : "",
                    tx.getProductSku(),
                    tx.getProductName(),
                    tx.getTransactionType().name(),
                    String.valueOf(tx.getQuantity()),
                    tx.getPerformedByName() != null ? tx.getPerformedByName() : "System",
                    tx.getDescription() != null ? tx.getDescription() : ""
            ));
        }

        report.addTotal("Total Transactions", String.valueOf(txs.size()));
        report.addTotal("Total Stock IN Units", String.valueOf(totalIn));
        report.addTotal("Total Stock OUT Units", String.valueOf(totalOut));
        return report;
    }

    private ReportData buildLowStockReport() {
        ReportData report = new ReportData(
                "Low-Stock Alert Report",
                List.of("ID", "SKU", "Product", "Category", "Supplier", "Available Qty", "Min Stock", "Deficit"));

        List<Product> lowProducts = productService.getLowStockProducts();
        long totalDeficit = 0;
        for (Product p : lowProducts) {
            int deficit = p.getRestockDeficit();
            totalDeficit += deficit;
            report.addRow(List.of(
                    String.valueOf(p.getId()),
                    p.getSku(),
                    p.getName(),
                    p.getCategoryName(),
                    p.getSupplierName(),
                    String.valueOf(p.getQuantity()),
                    String.valueOf(p.getMinStockLevel()),
                    String.valueOf(deficit)
            ));
        }

        report.addTotal("Low-Stock Products", String.valueOf(lowProducts.size()));
        report.addTotal("Total Restock Deficit", String.valueOf(totalDeficit) + " units");
        return report;
    }

    private ReportData buildSupplierReport() {
        ReportData report = new ReportData(
                "Supplier Directory & Product Linkage Report",
                List.of("ID", "Supplier Name", "Phone", "Email", "Address", "Linked Products"));

        List<Supplier> suppliers = supplierService.listSuppliers(null);
        int totalLinked = 0;
        for (Supplier s : suppliers) {
            totalLinked += s.getProductCount();
            report.addRow(List.of(
                    String.valueOf(s.getId()),
                    s.getName(),
                    s.getPhone(),
                    s.getEmail(),
                    s.getAddress(),
                    String.valueOf(s.getProductCount())
            ));
        }

        report.addTotal("Total Suppliers", String.valueOf(suppliers.size()));
        report.addTotal("Total Linked Products", String.valueOf(totalLinked));
        return report;
    }

    private String formatMoney(BigDecimal value) {
        return String.format("%.2f", value != null ? value : BigDecimal.ZERO);
    }
}
