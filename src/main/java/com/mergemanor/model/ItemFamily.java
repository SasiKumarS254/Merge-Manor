package com.mergemanor.model;

/**
 * Represents the family/category an item belongs to.
 * Each stage has one primary item family.
 */
public enum ItemFamily {
    WOOD("Wood", "🪵"),
    GARDEN("Garden", "🌿"),
    KITCHEN("Kitchen", "🍵"),
    WORKSHOP("Workshop", "🔧"),
    LIBRARY("Library", "📚"),
    GREENHOUSE("Greenhouse", "🌸"),
    COURTYARD("Courtyard", "⛲"),
    GUEST("Guest", "🕯️"),
    TREASURE("Treasure", "💎"),
    GRAND("Grand", "🏆");

    private final String displayName;
    private final String emoji;

    ItemFamily(String displayName, String emoji) {
        this.displayName = displayName;
        this.emoji = emoji;
    }

    public String getDisplayName() { return displayName; }
    public String getEmoji() { return emoji; }

    @Override
    public String toString() { return displayName; }
}
