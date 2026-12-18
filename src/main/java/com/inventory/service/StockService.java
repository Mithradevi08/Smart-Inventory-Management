package com.inventory.service;

import com.inventory.dao.StockTransactionDao;
import com.inventory.model.StockTransaction;
import com.inventory.model.User;
import com.inventory.util.SessionManager;
import com.inventory.util.ValidationException;

import java.util.List;

/**
 * Business logic for transactional Stock IN / Stock OUT operations.
 */
public class StockService {

    private final StockTransactionDao stockTransactionDao;

    public StockService(StockTransactionDao stockTransactionDao) {
        this.stockTransactionDao = stockTransactionDao;
    }

    public StockTransaction recordStock(int productId,
                                        StockTransaction.TransactionType type,
                                        int quantity,
                                        String description) {
        User current = SessionManager.requireAuthenticated();
        if (productId <= 0) {
            throw new ValidationException("Please select a product.");
        }
        if (type == null) {
            throw new ValidationException("Please select transaction type (IN or OUT).");
        }
        if (quantity <= 0) {
            throw new ValidationException("Quantity must be greater than zero.");
        }
        String cleanDesc = (description == null || description.isBlank())
                ? (type == StockTransaction.TransactionType.IN ? "Manual stock addition" : "Manual stock removal")
                : description.trim();

        return stockTransactionDao.recordMovement(productId, type, quantity, cleanDesc, current.getId());
    }

    public List<StockTransaction> listTransactions(String search, StockTransaction.TransactionType typeFilter) {
        SessionManager.requireAuthenticated();
        return stockTransactionDao.findAll(search, typeFilter, null);
    }
}
