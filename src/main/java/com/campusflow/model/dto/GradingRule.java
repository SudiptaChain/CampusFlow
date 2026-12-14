package com.campusflow.model.dto;

/**
 * Represents a configurable percentage-to-grade mapping rule.
 */
public class GradingRule {
    private final double minPercentage;
    private final String grade;
    private final double gradePoints;

    public GradingRule(double minPercentage, String grade, double gradePoints) {
        this.minPercentage = minPercentage;
        this.grade = grade;
        this.gradePoints = gradePoints;
    }

    public double getMinPercentage() {
        return minPercentage;
    }

    public String getGrade() {
        return grade;
    }

    public double getGradePoints() {
        return gradePoints;
    }
}
