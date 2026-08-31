package com.mergemanor.util;

import java.awt.*;
import java.io.InputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages fonts for the Merge Manor design system.
 * Loads custom fonts from resources, falls back to system fonts gracefully.
 */
public final class AppFonts {

    private static final Logger LOG = Logger.getLogger(AppFonts.class.getName());
    private AppFonts() {}

    // ─── Loaded fonts ─────────────────────────────────────────────────────────
    private static Font primaryFont;
    private static Font displayFont;

    static {
        loadFonts();
    }

    private static void loadFonts() {
        // Try to load Google Fonts-style fonts from resources
        primaryFont = loadFont("assets/fonts/Inter-Regular.ttf");
        displayFont = loadFont("assets/fonts/Cinzel-Regular.ttf");

        // Fallback to system fonts
        if (primaryFont == null) primaryFont = new Font("Segoe UI", Font.PLAIN, 14);
        if (displayFont == null) displayFont = new Font("Georgia", Font.BOLD, 14);
    }

    private static Font loadFont(String resourcePath) {
        try (InputStream in = AppFonts.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (in != null) {
                Font font = Font.createFont(Font.TRUETYPE_FONT, in);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
                return font;
            }
        } catch (Exception e) {
            LOG.log(Level.FINE, "Could not load font: " + resourcePath);
        }
        return null;
    }

    // ─── Public font factory methods ─────────────────────────────────────────

    /** Large display title (e.g. MERGE MANOR logo) */
    public static Font displayLarge() { return displayFont.deriveFont(Font.BOLD, 42f); }

    /** Stage/screen headings */
    public static Font displayMedium() { return displayFont.deriveFont(Font.BOLD, 28f); }

    /** Section titles */
    public static Font displaySmall() { return displayFont.deriveFont(Font.BOLD, 20f); }

    /** Normal body text */
    public static Font body() { return primaryFont.deriveFont(Font.PLAIN, 14f); }

    /** Smaller body text */
    public static Font bodySmall() { return primaryFont.deriveFont(Font.PLAIN, 12f); }

    /** Bold body text */
    public static Font bodyBold() { return primaryFont.deriveFont(Font.BOLD, 14f); }

    /** Button text */
    public static Font button() { return primaryFont.deriveFont(Font.BOLD, 15f); }

    /** Large score/number display */
    public static Font scoreLarge() { return primaryFont.deriveFont(Font.BOLD, 28f); }

    /** Timer display */
    public static Font timer() { return primaryFont.deriveFont(Font.BOLD, 22f); }

    /** HUD stats (score, moves) */
    public static Font hud() { return primaryFont.deriveFont(Font.BOLD, 16f); }

    /** Item name small label */
    public static Font itemLabel() { return primaryFont.deriveFont(Font.PLAIN, 10f); }

    /** Achievement description */
    public static Font caption() { return primaryFont.deriveFont(Font.PLAIN, 11f); }

    /** Large emoji/icon size (for items rendered as text) */
    public static Font emoji(float size) { return new Font(Font.DIALOG, Font.PLAIN, (int) size); }
}
