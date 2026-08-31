package com.mergemanor.model;

import java.time.LocalDateTime;

/**
 * Represents a player achievement.
 * Mirrors the 'achievements' database table row.
 */
public class Achievement {

    public static final String FIRST_MERGE        = "FIRST_MERGE";
    public static final String SPEED_RUNNER       = "SPEED_RUNNER";
    public static final String MASTER_MERGER      = "MASTER_MERGER";
    public static final String THREE_STAR_CHAMP   = "THREE_STAR_CHAMP";
    public static final String MANOR_EXPERT       = "MANOR_EXPERT";
    public static final String GRAND_MASTER       = "GRAND_MASTER";
    public static final String PERFECT_RUN        = "PERFECT_RUN";
    public static final String COMBO_KING         = "COMBO_KING";
    public static final String HINT_FREE          = "HINT_FREE";
    public static final String COMPLETE_ALL       = "COMPLETE_ALL";
    public static final String COMBO_LEGEND       = "COMBO_LEGEND";
    public static final String SCORE_TYCOON       = "SCORE_TYCOON";
    public static final String STAGE_CONQUEROR    = "STAGE_CONQUEROR";
    public static final String UNDAUNTED          = "UNDAUNTED";

    private final String key;
    private final String title;
    private final String description;
    private final String emoji;
    private final int    maxProgress;
    private final String difficulty;

    private boolean       unlocked;
    private int           progress;
    private LocalDateTime unlockedAt;

    public Achievement(String key, String title, String description, String emoji, int maxProgress, String difficulty) {
        this.key         = key;
        this.title       = title;
        this.description = description;
        this.emoji       = emoji;
        this.maxProgress = maxProgress;
        this.difficulty  = difficulty;
        this.unlocked    = false;
        this.progress    = 0;
    }

    // ─── Getters & Setters ───────────────────────────────────────────────────

    public String getKey()          { return key; }
    public String getTitle()        { return title; }
    public String getDescription()  { return description; }
    public String getEmoji()        { return emoji; }
    public int    getMaxProgress()  { return maxProgress; }
    public String getDifficulty()   { return difficulty; }

    public boolean isUnlocked()     { return unlocked; }
    public void    setUnlocked(boolean u) { this.unlocked = u; }

    public int     getProgress()    { return progress; }
    public void    setProgress(int p) {
        this.progress = Math.min(p, maxProgress);
        if (this.progress >= maxProgress && !unlocked) {
            unlocked = true;
            if (unlockedAt == null) unlockedAt = LocalDateTime.now();
        }
    }

    public LocalDateTime getUnlockedAt()    { return unlockedAt; }
    public void setUnlockedAt(LocalDateTime t) { this.unlockedAt = t; }

    public float getProgressPercent() {
        return maxProgress > 0 ? (float) progress / maxProgress : 0f;
    }

    @Override
    public String toString() {
        return "Achievement{" + key + " " + (unlocked ? "UNLOCKED" : progress + "/" + maxProgress) + "}";
    }

    // ─── Factory: all achievements ────────────────────────────────────────────

    public static Achievement[] createAll() {
        return new Achievement[] {
            new Achievement(FIRST_MERGE,      "Merger Initiate",  "Perform 100 total merges",                     "⚡", 100, "Easy"),
            new Achievement(SPEED_RUNNER,     "Speed Runner",     "Complete a level in under 20 seconds",         "🏃", 1, "Medium"),
            new Achievement(MASTER_MERGER,    "Elite Merger",     "Perform 5,000 total merges",                   "🔗", 5000, "Difficult"),
            new Achievement(THREE_STAR_CHAMP, "3-Star Conqueror", "Earn 3 stars on 45 different levels",          "⭐", 45, "Difficult"),
            new Achievement(MANOR_EXPERT,     "Manor Conqueror",  "Complete all 5 levels of 8 different stages",   "🏠", 8, "Difficult"),
            new Achievement(GRAND_MASTER,     "Grand Master",     "Complete all 50 levels",                       "👑", 50, "Difficult"),
            new Achievement(PERFECT_RUN,      "Perfect Runs",     "Complete 15 levels with 3 stars and no hints", "✨", 15, "Difficult"),
            new Achievement(COMBO_KING,       "Combo King",       "Achieve a 8x combo",                           "🔥", 1, "Medium"),
            new Achievement(HINT_FREE,        "Fearless Solver",  "Complete 40 levels without using any hints",   "🧠", 40, "Difficult"),
            new Achievement(COMPLETE_ALL,     "Grand Manor Master","Complete the grand finale (Level 50)",        "🏰", 1, "Difficult"),
            
            // New Achievements
            new Achievement(COMBO_LEGEND,     "Combo Legend",     "Achieve a 15x combo",                          "💥", 1, "Difficult"),
            new Achievement(SCORE_TYCOON,     "Score Tycoon",     "Reach a total score of 1,000,000 points",      "💎", 1, "Difficult"),
            new Achievement(STAGE_CONQUEROR,  "Manor Legend",     "Unlock Stage 9 (Treasure Room)",              "🏰", 1, "Difficult"),
            new Achievement(UNDAUNTED,        "Undaunted",        "Complete 35 levels without using Undo",        "🛡️", 35, "Difficult")
        };
    }
}
