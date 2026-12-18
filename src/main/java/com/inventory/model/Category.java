package com.inventory.model;

/**
 * Represents a product category.
 */
public class Category extends BaseEntity {
    private String name;
    private String description;
    private int productCount;

    public Category() {
    }

    public Category(int id, String name, String description) {
        setId(id);
        this.name = name;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getProductCount() {
        return productCount;
    }

    public void setProductCount(int productCount) {
        this.productCount = productCount;
    }

    @Override
    public String toString() {
        return name != null ? name : "";
    }
}
