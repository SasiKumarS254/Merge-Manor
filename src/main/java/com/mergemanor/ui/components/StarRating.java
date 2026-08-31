package com.mergemanor.ui.components;

import com.mergemanor.util.AppColors;

import javax.swing.*;
import java.awt.*;

/**
 * Custom star rating display (1-3 stars).
 */
public class StarRating extends JPanel {

    private int filledStars;
    private int maxStars = 3;
    private int starSize = 24;

    public StarRating(int filledStars) {
        this.filledStars = filledStars;
        setOpaque(false);
        setPreferredSize(new Dimension(maxStars * (starSize + 4), starSize + 4));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int r = starSize / 2;
        int ir = starSize / 5;

        for (int i = 0; i < maxStars; i++) {
            int cx = i * (starSize + 4) + r;
            int cy = r;
            boolean filled = i < filledStars;
            g2.setColor(filled ? AppColors.STAR_FILLED : AppColors.STAR_EMPTY);
            drawStar(g2, cx, cy, r, ir, filled);
        }
        g2.dispose();
    }

    private void drawStar(Graphics2D g, int cx, int cy, int r, int ir, boolean filled) {
        int[] px = new int[10];
        int[] py = new int[10];
        for (int i = 0; i < 10; i++) {
            double angle = i * Math.PI / 5 - Math.PI / 2;
            int radius = (i % 2 == 0) ? r : ir;
            px[i] = cx + (int) (radius * Math.cos(angle));
            py[i] = cy + (int) (radius * Math.sin(angle));
        }
        if (filled) {
            g.fillPolygon(px, py, 10);
        } else {
            g.setStroke(new BasicStroke(1.5f));
            g.drawPolygon(px, py, 10);
        }
    }

    public void setFilledStars(int n) {
        this.filledStars = n;
        repaint();
    }

    public void setStarSize(int size) {
        this.starSize = size;
        setPreferredSize(new Dimension(maxStars * (size + 4), size + 4));
        repaint();
    }
}
