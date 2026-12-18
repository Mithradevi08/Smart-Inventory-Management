package com.inventory.service;

import com.inventory.dao.DashboardDao;
import com.inventory.model.DashboardStats;
import com.inventory.util.SessionManager;

/**
 * Provides live dashboard statistics from the database.
 */
public class DashboardService {

    private final DashboardDao dashboardDao;

    public DashboardService(DashboardDao dashboardDao) {
        this.dashboardDao = dashboardDao;
    }

    public DashboardStats getStats() {
        SessionManager.requireAuthenticated();
        return dashboardDao.loadStats();
    }
}
