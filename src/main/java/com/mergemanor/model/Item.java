package com.mergemanor.model;

import java.util.Objects;

/**
 * Represents a single game item with its family, tier, and display properties.
 * Items are immutable value objects — board cells hold references to them.
 *
 * Merge rule: two identical items (same family AND same tier) merge into
 * the next-tier item of the same family. Max-tier items cannot merge.
 */
public class Item {

    private final ItemFamily family;
    private final int tier;           // 1 = lowest, 5 = max
    private final String id;          // unique identifier e.g. "WOOD_1"
    private final String name;        // display name e.g. "Twig"
    private final String emoji;       // visual emoji fallback
    private final int baseScore;      // score awarded when this item is created via merge
    private final boolean isMaxTier;  // true when tier == max for this family

    public Item(ItemFamily family, int tier, String id, String name, String emoji, int baseScore, boolean isMaxTier) {
        this.family = Objects.requireNonNull(family, "family must not be null");
        if (tier < 1) throw new IllegalArgumentException("Tier must be >= 1, got: " + tier);
        this.tier = tier;
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.emoji = Objects.requireNonNull(emoji, "emoji must not be null");
        this.baseScore = baseScore;
        this.isMaxTier = isMaxTier;
    }

    // ─── Getters ─────────────────────────────────────────────────────────────

    public ItemFamily getFamily()  { return family; }
    public int getTier()           { return tier; }
    public String getId()          { return id; }
    public String getName()        { return name; }
    public String getEmoji()       { return emoji; }
    public int getBaseScore()      { return baseScore; }
    public boolean isMaxTier()     { return isMaxTier; }

    /**
     * Two items are merge-compatible when they have the SAME family AND the SAME tier.
     * Max-tier items return false regardless.
     */
    public boolean isMergeCompatible(Item other) {
        if (other == null)     return false;
        if (this.isMaxTier)    return false;
        return this.family == other.family && this.tier == other.tier;
    }

    // ─── Equality (by id) ────────────────────────────────────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Item)) return false;
        Item item = (Item) o;
        return id.equals(item.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return String.format("Item{%s tier=%d name='%s'}", family, tier, name);
    }
}
