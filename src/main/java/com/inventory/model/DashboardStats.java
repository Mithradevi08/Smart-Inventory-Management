package com.inventory.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * Aggregated real-time statistics and recent records for the Dashboard.
 */
public class DashboardStats {
    private int totalProducts;
    private int totalCategories;
    private int totalSuppliers;
    private long totalStockQuantity;
    private int totalSalesCount;
    private BigDecimal totalSalesAmount = BigDecimal.ZERO;
    private int lowStockCount;
    private List<Product> lowStockProducts = Collections.emptyList();
    private List<Sale> recentSales = Collections.emptyList();
    private List<StockTransaction> recentTransactions = Collections.emptyList();

    public int getTotalProducts() {
        return totalProducts;
    }

    public void setTotalProducts(int totalProducts) {
        this.totalProducts = totalProducts;
    }

    public int getTotalCategories() {
        return totalCategories;
    }

    public void setTotalCategories(int totalCategories) {
        this.totalCategories = totalCategories;
    }

    public int getTotalSuppliers() {
        return totalSuppliers;
    }

    public void setTotalSuppliers(int totalSuppliers) {
        this.totalSuppliers = totalSuppliers;
    }

    public long getTotalStockQuantity() {
        return totalStockQuantity;
    }

    public void setTotalStockQuantity(long totalStockQuantity) {
        this.totalStockQuantity = totalStockQuantity;
    }

    public int getTotalSalesCount() {
        return totalSalesCount;
    }

    public void setTotalSalesCount(int totalSalesCount) {
        this.totalSalesCount = totalSalesCount;
    }

    public BigDecimal getTotalSalesAmount() {
        return totalSalesAmount;
    }

    public void setTotalSalesAmount(BigDecimal totalSalesAmount) {
        this.totalSalesAmount = totalSalesAmount;
    }

    public int getLowStockCount() {
        return lowStockCount;
    }

    public void setLowStockCount(int lowStockCount) {
        this.lowStockCount = lowStockCount;
    }

    public List<Product> getLowStockProducts() {
        return lowStockProducts;
    }

    public void setLowStockProducts(List<Product> lowStockProducts) {
        this.lowStockProducts = lowStockProducts;
    }

    public List<Sale> getRecentSales() {
        return recentSales;
    }

    public void setRecentSales(List<Sale> recentSales) {
        this.recentSales = recentSales;
    }

    public List<StockTransaction> getRecentTransactions() {
        return recentTransactions;
    }

    public void setRecentTransactions(List<StockTransaction> recentTransactions) {
        this.recentTransactions = recentTransactions;
    }
}
