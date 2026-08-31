package com.mergemanor.ui.screens;

import com.mergemanor.assets.AssetManager;
import com.mergemanor.util.AppColors;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Base class for all Merge Manor screens.
 * Handles themed background painting and provides utility helpers.
 */
public abstract class BaseScreen extends JPanel {

    protected int stageTheme = 0;   // 0 = default manor theme, 1-10 = stage-specific

    protected BaseScreen() {
        setOpaque(true);
        setBackground(AppColors.BACKGROUND);
        setLayout(new BorderLayout());
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (stageTheme > 0) {
            // Stage-specific background
            BufferedImage bg = AssetManager.getStageBackground(stageTheme, getWidth(), getHeight());
            g2.drawImage(bg, 0, 0, getWidth(), getHeight(), null);
        } else {
            // ── Figma-accurate radial vignette ──────────────────────────────
            // Fill base with deep edge color
            g2.setColor(AppColors.FIGMA_BG_EDGE);
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Radial gradient: warm chocolate center → deep black edges
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;
            int radius = (int)(Math.max(getWidth(), getHeight()) * 0.72f);
            java.awt.RadialGradientPaint radial = new java.awt.RadialGradientPaint(
                cx, cy, radius,
                new float[]{ 0f, 0.45f, 1f },
                new java.awt.Color[]{
                    AppColors.FIGMA_BG_TOP,         // warm centre
                    AppColors.CHOCOLATE_DARK,        // mid chocolate
                    AppColors.FIGMA_BG_EDGE          // near-black edge
                }
            );
            g2.setPaint(radial);
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        g2.dispose();
    }

    // ─── Utility methods for child screens ───────────────────────────────────

    /** Creates a styled section panel with rounded corners. */
    protected JPanel createCard(Color background, int arc) {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(background);
                g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), arc, arc));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        return card;
    }

    /** Creates a styled label with the manor color palette. */
    protected JLabel styledLabel(String text, Font font, Color color) {
        JLabel label = new JLabel(text) {
            @Override
            public void setText(String text) {
                super.setText(text);
                updateLabelFont(this, font);
            }
        };
        updateLabelFont(label, font);
        label.setForeground(color);
        label.setOpaque(false);
        return label;
    }

    private void updateLabelFont(JLabel label, Font font) {
        String text = label.getText();
        if (text != null && !text.isEmpty()) {
            boolean hasSymbol = false;
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) > 255) {
                    hasSymbol = true;
                    break;
                }
            }
            if (hasSymbol) {
                label.setFont(new Font(Font.DIALOG, font.getStyle(), font.getSize()));
                return;
            }
        }
        label.setFont(font);
    }

    /** Creates a subtle divider line. */
    protected JSeparator separator() {
        JSeparator sep = new JSeparator();
        sep.setForeground(AppColors.SEPARATOR);
        sep.setBackground(AppColors.SEPARATOR);
        return sep;
    }

    /** Creates rigid spacer. */
    protected Component vSpace(int height) {
        return Box.createRigidArea(new Dimension(0, height));
    }

    protected Component hSpace(int width) {
        return Box.createRigidArea(new Dimension(width, 0));
    }
}
