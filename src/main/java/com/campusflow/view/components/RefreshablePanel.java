package com.campusflow.view.components;

/**
 * Contract for dashboard and module panels that reload data when navigated to.
 */
public interface RefreshablePanel {
    void refreshData();
}
