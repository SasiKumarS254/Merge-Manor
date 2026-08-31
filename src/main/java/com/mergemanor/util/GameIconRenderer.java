package com.mergemanor.util;

import java.awt.*;
import java.awt.geom.*;

/**
 * Handles drawing of custom vector icons and avatars for the Merge Manor UI.
 * Replaces unreliable Unicode characters/emojis to ensure consistent offline rendering.
 */
public final class GameIconRenderer {

    public enum IconType {
        NONE, PLAY, PAUSE, SETTINGS, PROFILE, TROPHY, MEDAL, LOCK, STAR, HOME, BACK, HINT, UNDO, TIMER, SCORE, MOVES, ACHIEVEMENTS, STATISTICS, EXIT, ADD
    }

    private GameIconRenderer() {}

    /**
     * Draws a vector icon of the specified type in the given rectangle.
     */
    public static void drawIcon(Graphics2D g2, IconType type, int x, int y, int size, Color color) {
        if (type == IconType.NONE) return;

        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);

        int cx = x + size / 2;
        int cy = y + size / 2;

        switch (type) {
            case NONE -> {}
            case PLAY -> {
                int[] px = { x + size * 9 / 32, x + size * 9 / 32, x + size * 26 / 32 };
                int[] py = { y + size * 7 / 32, y + size * 25 / 32, y + size / 2 };
                g.fillPolygon(px, py, 3);
            }
            case PAUSE -> {
                int w = Math.max(2, size / 6);
                int gap = Math.max(2, size / 5);
                g.fillRoundRect(cx - gap - w / 2, y + size / 4, w, size / 2, 4, 4);
                g.fillRoundRect(cx + gap - w / 2, y + size / 4, w, size / 2, 4, 4);
            }
            case SETTINGS -> {
                int outerR = size * 11 / 32;
                int innerR = size * 6 / 32;
                int teethCount = 8;
                g.setStroke(new BasicStroke(1.5f));
                for (int i = 0; i < teethCount; i++) {
                    Graphics2D gTeeth = (Graphics2D) g.create();
                    gTeeth.rotate(i * 2 * Math.PI / teethCount, cx, cy);
                    int toothW1 = size * 4 / 32;
                    int toothW2 = size * 3 / 32;
                    int toothH = size * 4 / 32;
                    int ty = cy - outerR;
                    int[] tx = { cx - toothW1 / 2, cx - toothW2 / 2, cx + toothW2 / 2, cx + toothW1 / 2 };
                    int[] tyPts = { ty + 1, ty - toothH, ty - toothH, ty + 1 };
                    gTeeth.fillPolygon(tx, tyPts, 4);
                    gTeeth.dispose();
                }
                g.fillOval(cx - outerR, cy - outerR, outerR * 2, outerR * 2);
                g.setColor(new Color(0x1F2937));
                g.fillOval(cx - innerR, cy - innerR, innerR * 2, innerR * 2);
            }
            case PROFILE -> {
                g.fillOval(cx - size / 5, cy - size * 7 / 20, size * 2 / 5, size * 2 / 5);
                g.fillArc(cx - size * 3 / 10, cy + size / 20, size * 3 / 5, size * 3 / 5, 0, 180);
            }
            case TROPHY -> {
                g.fillRoundRect(cx - size / 4, cy + size * 7 / 20, size / 2, size / 10, 2, 2);
                g.fillRect(cx - size / 16, cy + size / 10, size / 8, size * 5 / 20);
                int bowlW1 = size * 14 / 32;
                int bowlW2 = size * 6 / 32;
                int bowlH = size * 12 / 32;
                int bowlY = cy - size * 6 / 32;
                int[] bx = { cx - bowlW1 / 2, cx + bowlW1 / 2, cx + bowlW2 / 2, cx - bowlW2 / 2 };
                int[] byPts = { bowlY, bowlY, bowlY + bowlH, bowlY + bowlH };
                g.fillPolygon(bx, byPts, 4);
                g.fillRoundRect(cx - bowlW1 / 2 - 1, bowlY - 1, bowlW1 + 2, size / 16, 2, 2);
                g.setStroke(new BasicStroke(1.2f * (size / 16f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D.Float leftHandle = new Path2D.Float();
                leftHandle.moveTo(cx - bowlW1 / 2 + 2, bowlY + 4);
                leftHandle.curveTo(cx - size * 11 / 32, bowlY, cx - size * 11 / 32, bowlY + bowlH, cx - size * 3 / 32, bowlY + bowlH - 2);
                g.draw(leftHandle);
                Path2D.Float rightHandle = new Path2D.Float();
                rightHandle.moveTo(cx + bowlW1 / 2 - 2, bowlY + 4);
                rightHandle.curveTo(cx + size * 11 / 32, bowlY, cx + size * 11 / 32, bowlY + bowlH, cx + size * 3 / 32, bowlY + bowlH - 2);
                g.draw(rightHandle);
            }
            case MEDAL -> {
                g.setColor(new Color(0xDC2626));
                int[] rx1 = { cx - size / 6, cx - size / 24, cx - size / 12, cx - size / 6 };
                int[] ry1 = { y + size / 8, y + size / 8, cy + size * 6 / 20, cy + size * 4 / 20 };
                g.fillPolygon(rx1, ry1, 4);
                int[] rx2 = { cx + size / 24, cx + size / 6, cx + size / 6, cx + size / 12 };
                int[] ry2 = { y + size / 8, y + size / 8, cy + size * 4 / 20, cy + size * 6 / 20 };
                g.fillPolygon(rx2, ry2, 4);
                g.setColor(color);
                int discSize = size * 18 / 32;
                g.fillOval(cx - discSize / 2, cy - size / 8, discSize, discSize);
                g.setColor(AppColors.GOLD_LIGHT);
                g.setStroke(new BasicStroke(1.2f));
                int innerSize = discSize - 4;
                g.drawOval(cx - innerSize / 2, cy - size / 8 + 2, innerSize, innerSize);
            }
            case LOCK -> {
                g.setStroke(new BasicStroke(1.5f * (size / 16f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int shackleW = size * 10 / 32;
                int shackleH = size * 12 / 32;
                g.drawArc(cx - shackleW / 2, cy - shackleH, shackleW, shackleH * 2, 0, 180);
                int bodyW = size * 18 / 32;
                int bodyH = size * 14 / 32;
                g.fillRoundRect(cx - bodyW / 2, cy - bodyH / 2 + 2, bodyW, bodyH, 4, 4);
                g.setColor(new Color(0x1F2937));
                g.fillOval(cx - size / 16, cy + 1, size / 8, size / 8);
                g.fillRect(cx - size / 32, cy + 1 + size / 12, size / 16, size / 6);
            }
            case STAR -> {
                drawStarShape(g, cx, cy, size / 2, size / 5);
            }
            case HOME -> {
                int[] rx = { cx, x + size / 10, x + size - size / 10 };
                int[] ry = { y + size / 10, cy, cy };
                g.fillPolygon(rx, ry, 3);
                g.fillRect(x + size / 5, cy - 1, size * 3 / 5, size * 2 / 5 + 1);
                g.setColor(new Color(0x111827));
                g.fillRect(cx - size / 12, cy + size * 3 / 20, size / 6, size / 4);
            }
            case BACK -> {
                g.setStroke(new BasicStroke(size / 8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(cx + size / 4, cy, cx - size / 4, cy);
                g.drawLine(cx - size / 4, cy, cx, cy - size / 4);
                g.drawLine(cx - size / 4, cy, cx, cy + size / 4);
            }
            case HINT -> {
                int bulbR = size * 10 / 32;
                g.fillOval(cx - bulbR, cy - size * 10 / 32, bulbR * 2, bulbR * 2);
                int neckW = size * 8 / 32;
                int neckH = size * 4 / 32;
                g.fillRect(cx - neckW / 2, cy - size * 2 / 32, neckW, neckH);
                g.setColor(new Color(0x9CA3AF));
                int screwW = size * 8 / 32;
                int screwH = size * 3 / 32;
                g.fillRoundRect(cx - screwW / 2, cy + size * 4 / 32, screwW, screwH, 2, 2);
                g.fillRoundRect(cx - screwW / 3, cy + size * 8 / 32, (screwW * 2) / 3, screwH - 1, 1, 1);
                g.setColor(AppColors.GOLD_LIGHT);
                g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D.Float fil = new Path2D.Float();
                fil.moveTo(cx - size / 12, cy - size * 2 / 32);
                fil.lineTo(cx - size / 12, cy - size * 6 / 32);
                fil.quadTo(cx, cy - size * 12 / 32, cx + size / 12, cy - size * 6 / 32);
                fil.lineTo(cx + size / 12, cy - size * 2 / 32);
                g.draw(fil);
                g.setColor(new Color(0xFBBF24));
                g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int rays = 8;
                for (int i = 0; i < rays; i++) {
                    double angle = i * 2 * Math.PI / rays;
                    int r1 = size * 11 / 32;
                    int r2 = size * 15 / 32;
                    int x1 = cx + (int) (r1 * Math.cos(angle));
                    int y1 = cy - size * 4 / 32 + (int) (r1 * Math.sin(angle));
                    int x2 = cx + (int) (r2 * Math.cos(angle));
                    int y2 = cy - size * 4 / 32 + (int) (r2 * Math.sin(angle));
                    g.drawLine(x1, y1, x2, y2);
                }
            }
            case UNDO -> {
                g.setStroke(new BasicStroke(size / 8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int r = size * 7 / 20;
                g.drawArc(cx - r, cy - r, r * 2, r * 2, -45, 270);
                int ax = cx - r;
                int ay = cy - 2;
                g.drawLine(ax, ay, ax + size / 5, ay - size / 20);
                g.drawLine(ax, ay, ax - size / 20, ay + size / 5);
            }
            case TIMER -> {
                g.setStroke(new BasicStroke(size / 10f));
                g.drawOval(cx - size / 3, cy - size / 3 + size / 24, size * 2 / 3, size * 2 / 3);
                g.fillRect(cx - size / 8, y + size / 20, size / 4, size / 12);
                g.setStroke(new BasicStroke(size / 12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(cx, cy + size / 24, cx, cy - size * 3 / 16);
                g.drawLine(cx, cy + size / 24, cx + size * 3 / 16, cy + size / 24);
            }
            case SCORE -> {
                // Shiny Diamond shape
                int[] dx = { cx, x + size * 13 / 16, cx, x + size * 3 / 16 };
                int[] dy = { y + size * 3 / 16, cy, y + size * 13 / 16, cy };
                g.fillPolygon(dx, dy, 4);
                g.setColor(new Color(255, 255, 255, 140));
                g.drawLine(cx, y + size * 3 / 16, cx, y + size * 13 / 16);
                g.drawLine(x + size * 3 / 16, cy, x + size * 13 / 16, cy);
            }
            case MOVES -> {
                // Footsteps / double chevron
                g.setStroke(new BasicStroke(size / 8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(cx - size / 4, cy - size / 4, cx, cy);
                g.drawLine(cx - size / 4, cy + size / 4, cx, cy);
                g.drawLine(cx, cy - size / 4, cx + size / 4, cy);
                g.drawLine(cx, cy + size / 4, cx + size / 4, cy);
            }
            case ACHIEVEMENTS -> {
                // Gold crest ribbon
                g.setColor(new Color(0xD97706)); // dark gold
                int[] rx1 = { cx - size / 4, cx - size / 16, cx - size / 8 };
                int[] ry1 = { cy, cy, cy + size * 3 / 8 };
                g.fillPolygon(rx1, ry1, 3);
                int[] rx2 = { cx + size / 16, cx + size / 4, cx + size / 8 };
                int[] ry2 = { cy, cy, cy + size * 3 / 8 };
                g.fillPolygon(rx2, ry2, 3);

                g.setColor(AppColors.GOLD);
                g.fillOval(cx - size / 4, cy - size / 3, size / 2, size / 2);
                g.setColor(AppColors.GOLD_LIGHT);
                g.setStroke(new BasicStroke(1f));
                g.drawOval(cx - size / 4, cy - size / 3, size / 2, size / 2);
            }
            case STATISTICS -> {
                int w = Math.max(3, size / 6);
                int gap = Math.max(2, size / 12);
                g.fillRect(cx - w - gap, cy + size / 20, w, size * 3 / 10);
                g.fillRect(cx, cy - size / 10, w, size * 9 / 20);
                g.fillRect(cx + w + gap, cy - size * 5 / 20, w, size * 12 / 20);
            }
            case EXIT -> {
                g.setStroke(new BasicStroke(size / 6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(cx - size / 4, cy - size / 4, cx + size / 4, cy + size / 4);
                g.drawLine(cx + size / 4, cy - size / 4, cx - size / 4, cy + size / 4);
            }
            case ADD -> {
                g.setStroke(new BasicStroke(size / 8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(cx - size / 4, cy, cx + size / 4, cy);
                g.drawLine(cx, cy - size / 4, cx, cy + size / 4);
            }
        }
        g.dispose();
    }

    /**
     * Renders a beautiful vector avatar for the player selection/launcher panel.
     */
    public static void drawAvatar(Graphics2D g2, int index, int x, int y, int size, Color baseColor) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = x + size / 2;
        int cy = y + size / 2;

        // Draw background base disc
        g.setColor(AppColors.withAlpha(baseColor, 50));
        g.fillOval(x + 2, y + 2, size - 4, size - 4);
        g.setColor(baseColor);
        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(x + 2, y + 2, size - 4, size - 4);

        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        switch (index) {
            case 0 -> { // Lord (Crown profile)
                // Head silhouette
                g.setColor(new Color(0xF5E6C8)); // cream skin
                g.fillOval(cx - size / 4, cy - size / 8, size / 2, size / 2);
                // Golden crown
                g.setColor(AppColors.GOLD);
                int[] cxpts = { cx - size / 4, cx - size / 6, cx, cx + size / 6, cx + size / 4 };
                int[] cypts = { cy - size / 8, cy - size / 4, cy - size * 3 / 16, cy - size / 4, cy - size / 8 };
                g.fillPolygon(cxpts, cypts, 5);
                g.setColor(AppColors.GOLD_LIGHT);
                g.drawPolygon(cxpts, cypts, 5);
            }
            case 1 -> { // Lady (Tiara profile)
                g.setColor(new Color(0xF5E6C8));
                g.fillOval(cx - size / 4, cy - size / 8, size / 2, size / 2);
                // Emerald tiara
                g.setColor(new Color(0xC0C0C0)); // silver band
                g.drawArc(cx - size / 4, cy - size / 8, size / 2, size / 4, 30, 120);
                g.setColor(AppColors.EMERALD); // center gem
                g.fillOval(cx - 4, cy - size * 3 / 16, 8, 8);
            }
            case 2 -> { // Mage (Wizard hat)
                g.setColor(new Color(0x3B82F6)); // purple-blue hat
                Path2D.Float hat = new Path2D.Float();
                hat.moveTo(cx - size / 3, cy + size / 4);
                hat.lineTo(cx - size / 8, cy - size / 3);
                hat.quadTo(cx, cy - size * 7 / 16, cx + size / 8, cy - size / 3);
                hat.lineTo(cx + size / 3, cy + size / 4);
                hat.closePath();
                g.fill(hat);
                // Brim
                g.fillOval(cx - size * 3 / 8, cy + size / 5, size * 3 / 4, size / 8);
                // Star decoration
                g.setColor(AppColors.GOLD);
                drawStarShape(g, cx, cy - size / 8, size / 8, size / 20);
            }
            case 3 -> { // Knight (Helmet)
                g.setColor(new Color(0x9CA3AF)); // steel helmet
                g.fillRoundRect(cx - size / 4, cy - size / 4, size / 2, size / 2, 8, 8);
                // Gold visor
                g.setColor(AppColors.GOLD);
                g.fillRect(cx - size / 5, cy - size / 8, size * 2 / 5, size / 6);
                g.setColor(new Color(0xDC2626)); // red plume feathers
                g.fillOval(cx - 6, cy - size * 7 / 16, 12, 12);
                g.drawLine(cx, cy - size / 4, cx, cy - size * 6 / 16);
            }
            case 4 -> { // Elf (Green hood, pointed ears)
                g.setColor(AppColors.EMERALD_DARK); // green hood
                g.fillOval(cx - size / 4, cy - size / 4, size / 2, size / 2 + 10);
                g.setColor(new Color(0xF5E6C8)); // skin face triangle
                int[] fx = { cx, cx - size / 6, cx + size / 6 };
                int[] fy = { cy - size / 8, cy + size / 4, cy + size / 4 };
                g.fillPolygon(fx, fy, 3);
                // Ears
                g.setColor(new Color(0xF5E6C8));
                int[] lex = { cx - size / 4, cx - size * 3 / 8, cx - size / 4 };
                int[] ley = { cy, cy - size / 10, cy + size / 10 };
                g.fillPolygon(lex, ley, 3);
                int[] rex = { cx + size / 4, cx + size * 3 / 8, cx + size / 4 };
                int[] rey = { cy, cy - size / 10, cy + size / 10 };
                g.fillPolygon(rex, rey, 3);
            }
            case 5 -> { // Hero (Shield with star)
                // Shield shape
                g.setColor(new Color(0x1E3A8A)); // blue backing
                Path2D.Float shield = new Path2D.Float();
                shield.moveTo(cx - size / 4, cy - size / 4);
                shield.lineTo(cx + size / 4, cy - size / 4);
                shield.lineTo(cx + size / 4, cy);
                shield.quadTo(cx + size / 4, cy + size * 3 / 8, cx, cy + size * 7 / 16);
                shield.quadTo(cx - size / 4, cy + size * 3 / 8, cx - size / 4, cy);
                shield.closePath();
                g.fill(shield);
                g.setColor(new Color(0x9CA3AF)); // steel trim
                g.draw(shield);
                // Central gold star
                g.setColor(AppColors.GOLD);
                drawStarShape(g, cx, cy, size / 6, size / 15);
            }
        }

        g.dispose();
    }

    private static void drawStarShape(Graphics2D g, int cx, int cy, int r, int ir) {
        int[] px = new int[10];
        int[] py = new int[10];
        for (int i = 0; i < 10; i++) {
            double angle = i * Math.PI / 5 - Math.PI / 2;
            int radius = (i % 2 == 0) ? r : ir;
            px[i] = cx + (int) (radius * Math.cos(angle));
            py[i] = cy + (int) (radius * Math.sin(angle));
        }
        g.fillPolygon(px, py, 10);
    }
}
