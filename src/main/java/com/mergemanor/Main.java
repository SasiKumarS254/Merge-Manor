package com.mergemanor;

import com.mergemanor.db.DatabaseManager;
import com.mergemanor.ui.MainFrame;
import com.mergemanor.ui.ScreenManager;

import javax.swing.*;
import java.awt.*;
import java.util.logging.Logger;

/**
 * Application entry point.
 *
 * Startup sequence:
 *  1. Set LAF to cross-platform (not system) to allow custom painting
 *  2. Enable hardware acceleration hints
 *  3. Show the main frame
 *  4. Start with SplashScreen (which auto-navigates to PlayerSetup)
 *  5. Initialize DatabaseManager in background
 */
public class Main {

    private static final Logger LOG = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        // Enable hardware acceleration
        System.setProperty("sun.java2d.opengl", "true");
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        SwingUtilities.invokeLater(() -> {
            try {
                // Cross-platform LAF for full custom painting control
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception e) {
                LOG.warning("Could not set LAF: " + e.getMessage());
            }

            configureUI();

            MainFrame frame = MainFrame.getInstance();
            frame.setVisible(true);

            // Start background music
            com.mergemanor.util.SoundManager.getInstance().startMusic();

            // Navigate to splash (which will check for existing player)
            ScreenManager.getInstance().navigate(ScreenManager.Screen.SPLASH);

            // Initialize DB in background (non-blocking)
            Thread dbThread = new Thread(() -> {
                DatabaseManager.getInstance();
                LOG.info("Database initialized.");
            }, "DB-Init");
            dbThread.setDaemon(true);
            dbThread.start();
        });

        // Shutdown hook: clean up DB connection
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            DatabaseManager.getInstance().close();
            LOG.info("Merge Manor shutting down.");
        }, "ShutdownHook"));
    }

    private static void configureUI() {
        // Remove default focus border from buttons
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));
        UIManager.put("ToggleButton.focus", new Color(0, 0, 0, 0));
        UIManager.put("Panel.background", com.mergemanor.util.AppColors.BACKGROUND);

        // Tooltip styling
        UIManager.put("ToolTip.background", com.mergemanor.util.AppColors.SURFACE_ELEVATED);
        UIManager.put("ToolTip.foreground", com.mergemanor.util.AppColors.TEXT_PRIMARY);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(com.mergemanor.util.AppColors.SEPARATOR, 1, true));
        UIManager.put("ToolTip.font", com.mergemanor.util.AppFonts.bodySmall());

        // JDialog styling
        UIManager.put("OptionPane.background", com.mergemanor.util.AppColors.SURFACE_ELEVATED);
        UIManager.put("OptionPane.messageForeground", com.mergemanor.util.AppColors.TEXT_PRIMARY);
        UIManager.put("Panel.background", com.mergemanor.util.AppColors.SURFACE_ELEVATED);
    }
}
