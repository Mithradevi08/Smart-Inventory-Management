package com.inventory.service;

import com.inventory.dao.SaleDao;
import com.inventory.model.Sale;
import com.inventory.model.SaleItem;
import com.inventory.model.User;
import com.inventory.util.SessionManager;
import com.inventory.util.ValidationException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Business logic for creating sales, generating unique invoices, and querying sales history.
 */
public class SaleService {

    private static final DateTimeFormatter INV_DATE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final SaleDao saleDao;

    public SaleService(SaleDao saleDao) {
        this.saleDao = saleDao;
    }

    public Sale createSale(String customerName, List<SaleItem> cartItems) {
        User current = SessionManager.requireAuthenticated();
        if (cartItems == null || cartItems.isEmpty()) {
            throw new ValidationException("Please add at least one product to the sale cart.");
        }

        // Merge duplicate product lines cleanly so stock checks evaluate total requested qty.
        Map<Integer, SaleItem> merged = new LinkedHashMap<>();
        for (SaleItem item : cartItems) {
            if (item.getProductId() <= 0) {
                throw new ValidationException("Invalid product in cart.");
            }
            if (item.getQuantity() <= 0) {
                throw new ValidationException("Sale item quantity must be greater than zero.");
            }
            SaleItem existing = merged.get(item.getProductId());
            if (existing == null) {
                SaleItem copy = new SaleItem(item.getProductId(), item.getProductName(),
                        item.getProductSku(), item.getQuantity(), item.getUnitPrice());
                merged.put(item.getProductId(), copy);
            } else {
                existing.setQuantity(existing.getQuantity() + item.getQuantity());
            }
        }

        Sale sale = new Sale();
        sale.setInvoiceNumber(generateInvoiceNumber());
        sale.setCustomerName((customerName == null || customerName.isBlank())
                ? "Walk-in Customer" : customerName.trim());
        sale.setSoldBy(current.getId());
        sale.setItems(new ArrayList<>(merged.values()));

        return saleDao.createSaleTransactional(sale);
    }

    public List<Sale> searchSales(String invoiceSearch) {
        SessionManager.requireAuthenticated();
        return saleDao.findAll(invoiceSearch, null);
    }

    public Optional<Sale> getSaleDetails(int saleId) {
        SessionManager.requireAuthenticated();
        return saleDao.findByIdWithItems(saleId);
    }

    public static String generateInvoiceNumber() {
        String ts = LocalDateTime.now().format(INV_DATE);
        String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "INV-" + ts + "-" + suffix;
    }
}
