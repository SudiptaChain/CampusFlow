package com.campusflow.controller;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.dto.DashboardSummary;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.ReportService;
import com.campusflow.util.SessionManager;

public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    public DashboardSummary getDashboardSummary() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY);
        return reportService.getDashboardSummary();
    }
}
