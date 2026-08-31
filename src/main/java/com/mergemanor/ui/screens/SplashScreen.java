package com.mergemanor.ui.screens;

import com.mergemanor.ui.ScreenManager;
import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;

import javax.swing.*;
import java.awt.*;

/**
 * Animated splash screen shown at startup. (Refreshed)
 * Displays the Merge Manor logo with a fade-in, then auto-transitions.
 */
public class SplashScreen extends BaseScreen {

    private float logoAlpha = 0f;
    private float subtitleAlpha = 0f;
    private Timer animTimer;

    public SplashScreen() {
        setLayout(new GridBagLayout());
        setBackground(AppColors.BACKGROUND);
        startAnimation();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        // Background gradient
        GradientPaint gp = new GradientPaint(
            0, 0, new Color(0x3D2010),
            getWidth(), getHeight(), AppColors.BACKGROUND);
        g2.setPaint(gp);
        g2.fillRect(0, 0, getWidth(), getHeight());

        // Decorative glow behind logo
        if (logoAlpha > 0) {
            RadialGradientPaint radial = new RadialGradientPaint(
                cx, cy, 200,
                new float[]{0f, 1f},
                new Color[]{
                    AppColors.withAlpha(AppColors.GOLD, (int)(60 * logoAlpha)),
                    AppColors.withAlpha(AppColors.GOLD, 0)
                });
            g2.setPaint(radial);
            g2.fillOval(cx - 200, cy - 200, 400, 400);
        }

        // Vector Manor House icon
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, logoAlpha));
        int iconSize = 80;
        com.mergemanor.util.GameIconRenderer.drawIcon(g2, com.mergemanor.util.GameIconRenderer.IconType.HOME, cx - iconSize / 2, cy - 140, iconSize, AppColors.GOLD);

        // Logo text
        g2.setFont(AppFonts.displayLarge());
        FontMetrics fm = g2.getFontMetrics();
        String title = "MERGE MANOR";
        // Gold gradient for title
        GradientPaint textGrad = new GradientPaint(
            cx - 200, cy - 30, AppColors.GOLD_LIGHT,
            cx + 200, cy + 10, AppColors.GOLD_DARK);
        g2.setPaint(textGrad);
        g2.drawString(title, cx - fm.stringWidth(title) / 2, cy);

        // Subtitle
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, subtitleAlpha));
        g2.setFont(AppFonts.displaySmall());
        g2.setColor(AppColors.TEXT_SECONDARY);
        String subtitle = "Merge. Build. Master.";
        fm = g2.getFontMetrics();
        g2.drawString(subtitle, cx - fm.stringWidth(subtitle) / 2, cy + 45);

        // Loading dots
        if (subtitleAlpha > 0.5f) {
            g2.setFont(AppFonts.body());
            g2.setColor(AppColors.withAlpha(AppColors.TEXT_TERTIARY, (int)(180 * subtitleAlpha)));
            g2.drawString("Loading...", cx - 30, cy + 120);
        }

        g2.dispose();
    }

    private void startAnimation() {
        int[] phase = {0};
        animTimer = new Timer(30, e -> {
            phase[0]++;
            if (phase[0] < 30) {
                logoAlpha = Math.min(1f, phase[0] / 20f);
            } else if (phase[0] < 60) {
                subtitleAlpha = Math.min(1f, (phase[0] - 30) / 20f);
            } else if (phase[0] > 90) {
                animTimer.stop();
                ScreenManager.getInstance().navigate(ScreenManager.Screen.PLAYER_SETUP);
            }
            repaint();
        });
        animTimer.start();
    }
}
