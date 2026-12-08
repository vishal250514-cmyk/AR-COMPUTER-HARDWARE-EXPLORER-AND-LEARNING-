package com.arcomputer.model;

/**
 * Learning depth mode shared across Learning Centre, 3D Explorer, and AR Inspector.
 */
public enum AppMode {
    BEGINNER("Beginner Mode"),
    ADVANCED("Advanced Mode");

    private final String label;

    AppMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
