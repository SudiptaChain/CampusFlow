package com.campusflow.service;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.dto.DashboardSummary;

public interface ReportService {
    DashboardSummary getDashboardSummary() throws CampusFlowException;
}
