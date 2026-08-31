package com.mergemanor.model;

import java.util.*;

/**
 * Central registry of all game items.
 * Provides lookup by ID, family+tier, and next-tier resolution.
 * All items are registered exactly once at startup.
 */
public class ItemRegistry {

    private static ItemRegistry instance;

    /** All registered items, keyed by their unique ID. */
    private final Map<String, Item> itemsById = new LinkedHashMap<>();

    /** Items grouped by family, ordered by tier. */
    private final Map<ItemFamily, List<Item>> itemsByFamily = new EnumMap<>(ItemFamily.class);

    /** Singleton — call getInstance() */
    private ItemRegistry() {
        registerAllItems();
    }

    public static synchronized ItemRegistry getInstance() {
        if (instance == null) instance = new ItemRegistry();
        return instance;
    }

    // ─── Registration ────────────────────────────────────────────────────────

    private void register(Item item) {
        itemsById.put(item.getId(), item);
        itemsByFamily.computeIfAbsent(item.getFamily(), f -> new ArrayList<>()).add(item);
    }

    private void registerAllItems() {
        // ── WOOD (Stage 1 — Manor Entrance) ─────────────────────────────────
        register(new Item(ItemFamily.WOOD, 1, "WOOD_1", "Twig",    "🪵",  50,  false));
        register(new Item(ItemFamily.WOOD, 2, "WOOD_2", "Branch",  "🌲", 150,  false));
        register(new Item(ItemFamily.WOOD, 3, "WOOD_3", "Plank",   "🪚", 400,  false));
        register(new Item(ItemFamily.WOOD, 4, "WOOD_4", "Beam",    "🏗️",1000,  false));
        register(new Item(ItemFamily.WOOD, 5, "WOOD_5", "Cabinet", "🗄️",2500,  true));

        // ── GARDEN (Stage 2 — Garden) ────────────────────────────────────────
        register(new Item(ItemFamily.GARDEN, 1, "GARDEN_1", "Seed",    "🌱",  50,  false));
        register(new Item(ItemFamily.GARDEN, 2, "GARDEN_2", "Sprout",  "🌿", 150,  false));
        register(new Item(ItemFamily.GARDEN, 3, "GARDEN_3", "Flower",  "🌺", 400,  false));
        register(new Item(ItemFamily.GARDEN, 4, "GARDEN_4", "Bouquet", "💐",1000,  false));
        register(new Item(ItemFamily.GARDEN, 5, "GARDEN_5", "Garden",  "🌷",2500,  true));

        // ── KITCHEN (Stage 3 — Kitchen) ──────────────────────────────────────
        register(new Item(ItemFamily.KITCHEN, 1, "KITCHEN_1", "Cup",    "☕",  50,  false));
        register(new Item(ItemFamily.KITCHEN, 2, "KITCHEN_2", "Teapot", "🫖", 150,  false));
        register(new Item(ItemFamily.KITCHEN, 3, "KITCHEN_3", "Basket", "🧺", 400,  false));
        register(new Item(ItemFamily.KITCHEN, 4, "KITCHEN_4", "Pantry", "🏺",1000,  false));
        register(new Item(ItemFamily.KITCHEN, 5, "KITCHEN_5", "Feast",  "🍽️",2500,  true));

        // ── WORKSHOP (Stage 4 — Workshop) ────────────────────────────────────
        register(new Item(ItemFamily.WORKSHOP, 1, "WORKSHOP_1", "Nail",      "🔩",  50,  false));
        register(new Item(ItemFamily.WORKSHOP, 2, "WORKSHOP_2", "Tool",      "🔧", 150,  false));
        register(new Item(ItemFamily.WORKSHOP, 3, "WORKSHOP_3", "Toolbox",   "🧰", 400,  false));
        register(new Item(ItemFamily.WORKSHOP, 4, "WORKSHOP_4", "Workbench", "⚙️",1000,  false));
        register(new Item(ItemFamily.WORKSHOP, 5, "WORKSHOP_5", "Forge",     "⚒️",2500,  true));

        // ── LIBRARY (Stage 5 — Library) ──────────────────────────────────────
        register(new Item(ItemFamily.LIBRARY, 1, "LIBRARY_1", "Note",     "📝",  50,  false));
        register(new Item(ItemFamily.LIBRARY, 2, "LIBRARY_2", "Book",     "📖", 150,  false));
        register(new Item(ItemFamily.LIBRARY, 3, "LIBRARY_3", "Tome",     "📕", 400,  false));
        register(new Item(ItemFamily.LIBRARY, 4, "LIBRARY_4", "Bookcase", "📚",1000,  false));
        register(new Item(ItemFamily.LIBRARY, 5, "LIBRARY_5", "Archive",  "🏛️",2500,  true));

        // ── GREENHOUSE (Stage 6 — Greenhouse) ────────────────────────────────
        register(new Item(ItemFamily.GREENHOUSE, 1, "GREENHOUSE_1", "Bulb",         "💡",  50,  false));
        register(new Item(ItemFamily.GREENHOUSE, 2, "GREENHOUSE_2", "Fern",         "🌿", 150,  false));
        register(new Item(ItemFamily.GREENHOUSE, 3, "GREENHOUSE_3", "Orchid",       "🌸", 400,  false));
        register(new Item(ItemFamily.GREENHOUSE, 4, "GREENHOUSE_4", "Terrarium",    "🪴",1000,  false));
        register(new Item(ItemFamily.GREENHOUSE, 5, "GREENHOUSE_5", "Conservatory", "🌿",2500,  true));

        // ── COURTYARD (Stage 7 — Courtyard) ──────────────────────────────────
        register(new Item(ItemFamily.COURTYARD, 1, "COURTYARD_1", "Stone",    "🪨",  50,  false));
        register(new Item(ItemFamily.COURTYARD, 2, "COURTYARD_2", "Fountain", "⛲", 150,  false));
        register(new Item(ItemFamily.COURTYARD, 3, "COURTYARD_3", "Statue",   "🗿", 400,  false));
        register(new Item(ItemFamily.COURTYARD, 4, "COURTYARD_4", "Pavilion", "🏛️",1000,  false));
        register(new Item(ItemFamily.COURTYARD, 5, "COURTYARD_5", "Plaza",    "🏟️",2500,  true));

        // ── GUEST (Stage 8 — Guest House) ────────────────────────────────────
        register(new Item(ItemFamily.GUEST, 1, "GUEST_1", "Candle",     "🕯️",  50,  false));
        register(new Item(ItemFamily.GUEST, 2, "GUEST_2", "Lantern",    "🏮", 150,  false));
        register(new Item(ItemFamily.GUEST, 3, "GUEST_3", "Sconce",     "💡", 400,  false));
        register(new Item(ItemFamily.GUEST, 4, "GUEST_4", "Chandelier", "✨",1000,  false));
        register(new Item(ItemFamily.GUEST, 5, "GUEST_5", "Ballroom",   "🎭",2500,  true));

        // ── TREASURE (Stage 9 — Treasure Room) ───────────────────────────────
        register(new Item(ItemFamily.TREASURE, 1, "TREASURE_1", "Coin",   "🪙",  50,  false));
        register(new Item(ItemFamily.TREASURE, 2, "TREASURE_2", "Gem",    "💎", 150,  false));
        register(new Item(ItemFamily.TREASURE, 3, "TREASURE_3", "Goblet", "🏺", 400,  false));
        register(new Item(ItemFamily.TREASURE, 4, "TREASURE_4", "Crown",  "👑",1000,  false));
        register(new Item(ItemFamily.TREASURE, 5, "TREASURE_5", "Vault",  "🔐",2500,  true));

        // ── GRAND (Stage 10 — Grand Manor) ───────────────────────────────────
        register(new Item(ItemFamily.GRAND, 1, "GRAND_1", "Crest",  "🛡️",  50,  false));
        register(new Item(ItemFamily.GRAND, 2, "GRAND_2", "Emblem", "🔱", 150,  false));
        register(new Item(ItemFamily.GRAND, 3, "GRAND_3", "Seal",   "🦁", 400,  false));
        register(new Item(ItemFamily.GRAND, 4, "GRAND_4", "Trophy", "🏆",1000,  false));
        register(new Item(ItemFamily.GRAND, 5, "GRAND_5", "Manor",  "🏰",2500,  true));
    }

    // ─── Public API ──────────────────────────────────────────────────────────

    /**
     * Returns the item with the given ID, or null if not found.
     */
    public Item getById(String id) {
        return itemsById.get(id);
    }

    /**
     * Returns the item for the given family and tier, or null.
     */
    public Item getByFamilyAndTier(ItemFamily family, int tier) {
        List<Item> familyItems = itemsByFamily.get(family);
        if (familyItems == null) return null;
        for (Item item : familyItems) {
            if (item.getTier() == tier) return item;
        }
        return null;
    }

    /**
     * Returns the next-tier item for a given item (the merge result).
     * Returns null if the item is at max tier.
     */
    public Item getNextTier(Item item) {
        if (item == null || item.isMaxTier()) return null;
        return getByFamilyAndTier(item.getFamily(), item.getTier() + 1);
    }

    /**
     * Returns all items in a given family, ordered by tier ascending.
     */
    public List<Item> getFamily(ItemFamily family) {
        List<Item> items = itemsByFamily.get(family);
        return items != null ? Collections.unmodifiableList(items) : Collections.emptyList();
    }

    /**
     * Returns all registered items.
     */
    public Collection<Item> getAllItems() {
        return Collections.unmodifiableCollection(itemsById.values());
    }
}
