package com.inventory.service;

import com.inventory.dao.CategoryDao;
import com.inventory.model.Category;
import com.inventory.model.User;
import com.inventory.util.SessionManager;
import com.inventory.util.ValidationException;
import com.inventory.util.ValidationUtil;

import java.util.List;
import java.util.Optional;

/**
 * Business logic and validation for product categories.
 */
public class CategoryService {

    private final CategoryDao categoryDao;

    public CategoryService(CategoryDao categoryDao) {
        this.categoryDao = categoryDao;
    }

    public List<Category> listCategories(String search) {
        SessionManager.requireAuthenticated();
        return categoryDao.findAll(search);
    }

    public Category createCategory(String name, String description) {
        requireAdmin();
        String cleanName = ValidationUtil.requireNonBlank(name, "Category name");
        String cleanDesc = description != null ? description.trim() : "";

        if (categoryDao.findByName(cleanName).isPresent()) {
            throw new ValidationException("Category '" + cleanName + "' already exists.");
        }

        Category category = new Category();
        category.setName(cleanName);
        category.setDescription(cleanDesc);
        return categoryDao.create(category);
    }

    public Category updateCategory(int id, String name, String description) {
        requireAdmin();
        if (id <= 0) {
            throw new ValidationException("Please select a category to update.");
        }
        String cleanName = ValidationUtil.requireNonBlank(name, "Category name");
        String cleanDesc = description != null ? description.trim() : "";

        Optional<Category> existing = categoryDao.findByName(cleanName);
        if (existing.isPresent() && existing.get().getId() != id) {
            throw new ValidationException("Another category named '" + cleanName + "' already exists.");
        }

        Category category = new Category(id, cleanName, cleanDesc);
        categoryDao.update(category);
        return category;
    }

    public void deleteCategory(int id) {
        requireAdmin();
        if (id <= 0) {
            throw new ValidationException("Please select a category to delete.");
        }
        int productCount = categoryDao.countProducts(id);
        if (productCount > 0) {
            throw new ValidationException(
                    "Cannot delete category because " + productCount
                            + " product(s) are assigned to it. Reassign or remove those products first.");
        }
        categoryDao.delete(id);
    }

    private void requireAdmin() {
        User current = SessionManager.requireAuthenticated();
        if (current.getRole() != User.Role.ADMIN) {
            throw new ValidationException("Administrator privileges are required to modify categories.");
        }
    }
}
