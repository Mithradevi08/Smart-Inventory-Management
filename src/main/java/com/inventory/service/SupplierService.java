package com.inventory.service;

import com.inventory.dao.SupplierDao;
import com.inventory.model.Supplier;
import com.inventory.model.User;
import com.inventory.util.SessionManager;
import com.inventory.util.ValidationException;
import com.inventory.util.ValidationUtil;

import java.util.List;
import java.util.Optional;

/**
 * Business logic and validation for suppliers.
 */
public class SupplierService {

    private final SupplierDao supplierDao;

    public SupplierService(SupplierDao supplierDao) {
        this.supplierDao = supplierDao;
    }

    public List<Supplier> listSuppliers(String search) {
        SessionManager.requireAuthenticated();
        return supplierDao.findAll(search);
    }

    public Supplier createSupplier(String name, String phone, String email, String address) {
        requireAdmin();
        String cleanName = ValidationUtil.requireNonBlank(name, "Supplier name");
        String cleanPhone = ValidationUtil.validatePhone(phone);
        String cleanEmail = ValidationUtil.validateEmail(email);
        String cleanAddress = ValidationUtil.requireNonBlank(address, "Address");

        if (supplierDao.findByEmail(cleanEmail).isPresent()) {
            throw new ValidationException("Supplier email '" + cleanEmail + "' is already registered.");
        }

        Supplier supplier = new Supplier(0, cleanName, cleanPhone, cleanEmail, cleanAddress);
        return supplierDao.create(supplier);
    }

    public Supplier updateSupplier(int id, String name, String phone, String email, String address) {
        requireAdmin();
        if (id <= 0) {
            throw new ValidationException("Please select a supplier to update.");
        }
        String cleanName = ValidationUtil.requireNonBlank(name, "Supplier name");
        String cleanPhone = ValidationUtil.validatePhone(phone);
        String cleanEmail = ValidationUtil.validateEmail(email);
        String cleanAddress = ValidationUtil.requireNonBlank(address, "Address");

        Optional<Supplier> existing = supplierDao.findByEmail(cleanEmail);
        if (existing.isPresent() && existing.get().getId() != id) {
            throw new ValidationException("Another supplier already uses email '" + cleanEmail + "'.");
        }

        Supplier supplier = new Supplier(id, cleanName, cleanPhone, cleanEmail, cleanAddress);
        supplierDao.update(supplier);
        return supplier;
    }

    public void deleteSupplier(int id) {
        requireAdmin();
        if (id <= 0) {
            throw new ValidationException("Please select a supplier to delete.");
        }
        int productCount = supplierDao.countProducts(id);
        if (productCount > 0) {
            throw new ValidationException(
                    "Cannot delete supplier because " + productCount
                            + " product(s) are linked to it.");
        }
        supplierDao.delete(id);
    }

    private void requireAdmin() {
        User current = SessionManager.requireAuthenticated();
        if (current.getRole() != User.Role.ADMIN) {
            throw new ValidationException("Administrator privileges are required to modify suppliers.");
        }
    }
}
