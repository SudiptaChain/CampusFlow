package com.campusflow.config;

import com.campusflow.model.dto.GradingRule;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;

/**
 * Holds configurable institution-wide academic rules such as attendance threshold and grading scale.
 */
public final class AppConfig {
    private static final String PROPERTIES_FILE = "/app.properties";

    private static String institutionName = "CampusFlow Institute of Technology";
    private static String currentAcademicYear = "2026-2027";
    private static double attendanceThresholdPercent = 75.0;
    private static List<GradingRule> gradingRules = new ArrayList<>();

    static {
        load();
    }

    private AppConfig() {
    }

    private static void load() {
        Properties props = new Properties();
        try (InputStream is = AppConfig.class.getResourceAsStream(PROPERTIES_FILE)) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException ignored) {
            // Use defaults
        }

        institutionName = props.getProperty("app.institution.name", institutionName);
        currentAcademicYear = props.getProperty("app.academic.year", currentAcademicYear);
        try {
            attendanceThresholdPercent = Double.parseDouble(props.getProperty("app.attendance.threshold", "75.0"));
        } catch (NumberFormatException ignored) {
            attendanceThresholdPercent = 75.0;
        }

        String rulesText = props.getProperty("grading.rules",
                "90:A+:10.0,80:A:9.0,70:B+:8.0,60:B:7.0,50:C:6.0,40:D:5.0,0:F:0.0");
        gradingRules = parseGradingRules(rulesText);
    }

    public static List<GradingRule> parseGradingRules(String rulesText) {
        List<GradingRule> parsed = new ArrayList<>();
        if (rulesText != null && !rulesText.trim().isEmpty()) {
            String[] entries = rulesText.split(",");
            for (String entry : entries) {
                String[] parts = entry.trim().split(":");
                if (parts.length == 3) {
                    parsed.add(new GradingRule(
                            Double.parseDouble(parts[0].trim()),
                            parts[1].trim(),
                            Double.parseDouble(parts[2].trim())
                    ));
                }
            }
        }
        parsed.sort(Comparator.comparingDouble(GradingRule::getMinPercentage).reversed());
        return parsed;
    }

    public static String getInstitutionName() {
        return institutionName;
    }

    public static String getCurrentAcademicYear() {
        return currentAcademicYear;
    }

    public static void setCurrentAcademicYear(String academicYear) {
        if (academicYear != null && !academicYear.trim().isEmpty()) {
            currentAcademicYear = academicYear.trim();
        }
    }

    public static double getAttendanceThresholdPercent() {
        return attendanceThresholdPercent;
    }

    public static void setAttendanceThresholdPercent(double thresholdPercent) {
        if (thresholdPercent >= 0 && thresholdPercent <= 100) {
            attendanceThresholdPercent = thresholdPercent;
        }
    }

    public static List<GradingRule> getGradingRules() {
        return new ArrayList<>(gradingRules);
    }

    public static void setGradingRules(List<GradingRule> rules) {
        if (rules != null && !rules.isEmpty()) {
            List<GradingRule> copy = new ArrayList<>(rules);
            copy.sort(Comparator.comparingDouble(GradingRule::getMinPercentage).reversed());
            gradingRules = copy;
        }
    }
}
