package com.arcomputer.model;

/**
 * Unlockable achievement badge in the learning progress tracker.
 */
public class AchievementBadge {
    private final String code;
    private final String title;
    private final String description;
    private final boolean unlocked;
    private final String unlockedAt;

    public AchievementBadge(String code, String title, String description, boolean unlocked, String unlockedAt) {
        this.code = code;
        this.title = title;
        this.description = description;
        this.unlocked = unlocked;
        this.unlockedAt = unlockedAt;
    }

    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public boolean isUnlocked() { return unlocked; }
    public String getUnlockedAt() { return unlockedAt; }
}
