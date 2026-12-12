package com.briefready.enums;

public enum Category {
    PROJECT_TYPE("Project type"),
    PAGES_SCOPE("Pages & scope"),
    FEATURES("Features"),
    CONTENT_OWNERSHIP("Content ownership"),
    DEADLINE("Deadline"),
    BUDGET("Budget"),
    DESIGN_BRANDING("Design & branding"),
    PLATFORM_TECH("Platform & technology"),
    HOSTING_DOMAIN("Hosting & domain"),
    TARGET_AUDIENCE("Target audience"),
    RESPONSIBILITIES("Responsibilities"),
    CONSTRAINTS("Constraints"),
    ACCEPTANCE_CRITERIA("Definition of done");

    private final String defaultLabel;

    Category(String defaultLabel) {
        this.defaultLabel = defaultLabel;
    }

    public String getDefaultLabel() {
        return defaultLabel;
    }
}
