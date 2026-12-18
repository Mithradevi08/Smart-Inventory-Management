package com.inventory.service;

import com.inventory.dao.ProductDao;
import com.inventory.model.Product;
import com.inventory.model.User;
import com.inventory.util.SessionManager;
import com.inventory.util.ValidationException;
import com.inventory.util.ValidationUtil;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Business logic and validation for product management and inventory filtering.
 */
public class ProductService {

    private final ProductDao productDao;

    public ProductService(ProductDao productDao) {
        this.productDao = productDao;
    }

    public List<Product> searchProducts(String keyword, Integer categoryId, Integer supplierId, boolean lowStockOnly) {
        SessionManager.requireAuthenticated();
        return productDao.search(keyword, categoryId, supplierId, lowStockOnly);
    }

    public List<Product> getLowStockProducts() {
        SessionManager.requireAuthenticated();
        return productDao.search(null, null, null, true);
    }

    public Optional<Product> getById(int id) {
        SessionManager.requireAuthenticated();
        return productDao.findById(id);
    }

    public Product createProduct(String name, String sku, int categoryId, int supplierId,
                                 BigDecimal purchasePrice, BigDecimal sellingPrice,
                                 int quantity, int minStockLevel) {
        requireAdmin();
        Product product = validateProductInput(0, name, sku, categoryId, supplierId,
                purchasePrice, sellingPrice, quantity, minStockLevel);

        if (productDao.findBySku(product.getSku()).isPresent()) {
            throw new ValidationException("Product SKU '" + product.getSku() + "' already exists.");
        }
        return productDao.create(product);
    }

    public Product updateProduct(int id, String name, String sku, int categoryId, int supplierId,
                                 BigDecimal purchasePrice, BigDecimal sellingPrice,
                                 int quantity, int minStockLevel) {
        requireAdmin();
        if (id <= 0) {
            throw new ValidationException("Please select a product to update.");
        }
        Product product = validateProductInput(id, name, sku, categoryId, supplierId,
                purchasePrice, sellingPrice, quantity, minStockLevel);

        Optional<Product> existing = productDao.findBySku(product.getSku());
        if (existing.isPresent() && existing.get().getId() != id) {
            throw new ValidationException("Another product already uses SKU '" + product.getSku() + "'.");
        }
        productDao.update(product);
        return product;
    }

    public void deleteProduct(int id) {
        requireAdmin();
        if (id <= 0) {
            throw new ValidationException("Please select a product to delete.");
        }
        if (productDao.hasHistory(id)) {
            throw new ValidationException(
                    "Cannot delete product with existing sales or stock transaction history.");
        }
        productDao.delete(id);
    }

    private Product validateProductInput(int id, String name, String sku, int categoryId, int supplierId,
                                         BigDecimal purchasePrice, BigDecimal sellingPrice,
                                         int quantity, int minStockLevel) {
        String cleanName = ValidationUtil.requireNonBlank(name, "Product name");
        String cleanSku = ValidationUtil.validateSku(sku);
        if (categoryId <= 0) {
            throw new ValidationException("Please select a category.");
        }
        if (supplierId <= 0) {
            throw new ValidationException("Please select a supplier.");
        }
        ValidationUtil.requireNonNegativeDecimal(purchasePrice, "Purchase price");
        ValidationUtil.requireNonNegativeDecimal(sellingPrice, "Selling price");
        if (quantity < 0) {
            throw new ValidationException("Quantity cannot be negative.");
        }
        if (minStockLevel < 0) {
            throw new ValidationException("Minimum stock level cannot be negative.");
        }

        Product p = new Product();
        p.setId(id);
        p.setName(cleanName);
        p.setSku(cleanSku);
        p.setCategoryId(categoryId);
        p.setSupplierId(supplierId);
        p.setPurchasePrice(purchasePrice);
        p.setSellingPrice(sellingPrice);
        p.setQuantity(quantity);
        p.setMinStockLevel(minStockLevel);
        return p;
    }

    private void requireAdmin() {
        User current = SessionManager.requireAuthenticated();
        if (current.getRole() != User.Role.ADMIN) {
            throw new ValidationException("Administrator privileges are required to modify products.");
        }
    }
}
