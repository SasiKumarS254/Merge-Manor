package com.mergemanor.util;

import java.awt.Color;

/**
 * Centralized color palette for the Merge Manor design system.
 * Matches the Figma design: deep warm chocolate backgrounds, rich gold accents,
 * parchment text, teal hints — premium manor atmosphere.
 */
public final class AppColors {

    private AppColors() {}

    // ─── Base palette (Figma warm chocolate) ─────────────────────────────────
    public static final Color BACKGROUND        = new Color(0x0F0500);  // Near-black chocolate
    public static final Color SURFACE           = new Color(0x1A0900);  // Deep brown surface
    public static final Color SURFACE_ELEVATED  = new Color(0x251205);  // Raised panel
    public static final Color SURFACE_CARD      = new Color(0x321808);  // Card / cell background

    // ─── Figma radial glow gradient ───────────────────────────────────────────
    public static final Color FIGMA_BG_TOP      = new Color(0x3B1F0A);  // Warm center of radial glow
    public static final Color FIGMA_BG_EDGE     = new Color(0x0D0400);  // Dark edge vignette

    // ─── Text ─────────────────────────────────────────────────────────────────
    public static final Color TEXT_PRIMARY      = new Color(0xF5E6C8);  // Soft parchment white
    public static final Color TEXT_SECONDARY    = new Color(0xC8A045);  // Muted gold
    public static final Color TEXT_TERTIARY     = new Color(0x8A7250);  // Faded warm brown
    public static final Color TEXT_INVERSE      = new Color(0x0F0500);  // Dark on gold

    // ─── Accent ───────────────────────────────────────────────────────────────
    public static final Color GOLD              = new Color(0xD4A017);  // Figma title gold
    public static final Color GOLD_LIGHT        = new Color(0xF5C842);  // Star fill / hover gold
    public static final Color GOLD_DARK         = new Color(0xA07010);  // Pressed gold / border
    public static final Color GOLD_GLOW         = new Color(0xE8B84B);  // Selected cell glow
    public static final Color EMERALD           = new Color(0x10B981);  // Emerald green
    public static final Color EMERALD_LIGHT     = new Color(0x34D399);  // Light emerald / teal hint
    public static final Color EMERALD_DARK      = new Color(0x047857);  // Dark emerald

    // ─── Semantic ─────────────────────────────────────────────────────────────
    public static final Color SUCCESS           = new Color(0x10B981);  // Success green
    public static final Color SUCCESS_BG        = new Color(0x06302B);  // Success background
    public static final Color WARNING           = new Color(0xF59E0B);  // Warning orange
    public static final Color WARNING_BG        = new Color(0x4A220A);  // Warning background
    public static final Color ERROR             = new Color(0xEF4444);  // Error red
    public static final Color ERROR_BG          = new Color(0x4A0A0A);  // Error background
    public static final Color INFO              = new Color(0x3B82F6);  // Info blue
    public static final Color INFO_BG           = new Color(0x0F1F50);  // Info background

    // ─── Board ────────────────────────────────────────────────────────────────
    public static final Color BOARD_BG          = new Color(0x180900);  // Board background
    public static final Color CELL_EMPTY        = new Color(0x251206);  // Empty cell (dark warm)
    public static final Color CELL_OCCUPIED     = new Color(0x3A1C09);  // Occupied cell (warm brown)
    public static final Color CELL_LOCKED       = new Color(0x180800);  // Locked cell (near-black)
    public static final Color CELL_SELECTED     = new Color(0xE8B84B);  // Selected — gold glow
    public static final Color CELL_HINT         = new Color(0x34D399);  // Hint — teal glow
    public static final Color CELL_INVALID      = new Color(0xEF4444);  // Invalid drop — red
    public static final Color CELL_BORDER       = new Color(0x4A2510);  // Cell border warm brown

    // ─── Stage theme colors ──────────────────────────────────────────────────
    public static final Color STAGE_WOOD        = new Color(0x8B5E3C);
    public static final Color STAGE_GARDEN      = new Color(0x3A7D44);
    public static final Color STAGE_KITCHEN     = new Color(0xB5651D);
    public static final Color STAGE_WORKSHOP    = new Color(0x5C5C5C);
    public static final Color STAGE_LIBRARY     = new Color(0x4A4080);
    public static final Color STAGE_GREENHOUSE  = new Color(0x2E8B57);
    public static final Color STAGE_COURTYARD   = new Color(0x708090);
    public static final Color STAGE_GUEST       = new Color(0xB8860B);
    public static final Color STAGE_TREASURE    = new Color(0xDAA520);
    public static final Color STAGE_GRAND       = new Color(0x8B0000);

    // ─── Buttons ─────────────────────────────────────────────────────────────
    public static final Color BTN_PRIMARY       = new Color(0xC8921A);  // Figma gold pill button
    public static final Color BTN_PRIMARY_HOVER = new Color(0xE8B84B);  // Lighter gold on hover
    public static final Color BTN_PRIMARY_TEXT  = new Color(0x1A0800);  // Dark text on gold
    public static final Color BTN_SECONDARY     = new Color(0x321808);  // Dark warm secondary
    public static final Color BTN_SECONDARY_HOVER = new Color(0x4A2510);
    public static final Color BTN_OUTLINED      = new Color(0x5A3018);  // Outlined button border
    public static final Color BTN_DISABLED      = new Color(0x200E04);
    public static final Color BTN_DANGER        = new Color(0xEF4444);
    public static final Color BTN_DANGER_HOVER  = new Color(0xF87171);

    // ─── Stars ────────────────────────────────────────────────────────────────
    public static final Color STAR_FILLED       = new Color(0xF5C842);  // Vivid amber star
    public static final Color STAR_EMPTY        = new Color(0x3A1C09);  // Dim brown star

    // ─── Overlay ─────────────────────────────────────────────────────────────
    public static final Color OVERLAY_DARK      = new Color(0, 0, 0, 190);
    public static final Color OVERLAY_MEDIUM    = new Color(0, 0, 0, 130);

    // ─── Separator ───────────────────────────────────────────────────────────
    public static final Color SEPARATOR         = new Color(0x4A2510);  // Warm brown separator

    // ─── Parchment / Wood palette ────────────────────────────────────────────
    public static final Color PARCHMENT         = new Color(0xF5E6C8);  // Soft parchment cream
    public static final Color PARCHMENT_DARK    = new Color(0xDFCAAA);  // Shadow parchment
    public static final Color CHOCOLATE_BROWN   = new Color(0x3B1F0A);  // Rich warm brown (figma mid)
    public static final Color CHOCOLATE_DARK    = new Color(0x1A0900);  // Deep chocolate (figma dark)
    public static final Color AMBER_GLOW        = new Color(0xE8A020);  // Amber goal bar fill
    public static final Color GOLD_BORDER       = new Color(0xC8921A);  // Polished gold border

    // ─── Teal hint accent ────────────────────────────────────────────────────
    public static final Color TEAL_HINT         = new Color(0x34D399);  // Figma hint cell teal

    // ─── Utility ─────────────────────────────────────────────────────────────

    /** Creates a semi-transparent version of a color. */
    public static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    /** Lightens a color by a factor (0.0-1.0). */
    public static Color lighten(Color color, float factor) {
        int r = Math.min(255, (int)(color.getRed()   + (255 - color.getRed())   * factor));
        int g = Math.min(255, (int)(color.getGreen() + (255 - color.getGreen()) * factor));
        int b = Math.min(255, (int)(color.getBlue()  + (255 - color.getBlue())  * factor));
        return new Color(r, g, b);
    }

    /** Darkens a color by a factor (0.0-1.0). */
    public static Color darken(Color color, float factor) {
        int r = (int)(color.getRed()   * (1 - factor));
        int g = (int)(color.getGreen() * (1 - factor));
        int b = (int)(color.getBlue()  * (1 - factor));
        return new Color(r, g, b);
    }
}
