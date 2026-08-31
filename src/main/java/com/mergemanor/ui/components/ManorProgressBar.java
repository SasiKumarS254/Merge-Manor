package com.mergemanor.ui.components;

import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Custom rounded progress bar with label.
 */
public class ManorProgressBar extends JPanel {

    private float progress = 0f;   // 0.0 - 1.0
    private String label   = "";
    private Color fillColor;
    private Color bgColor;
    private int arcSize = 8;

    public ManorProgressBar() {
        this(AppColors.EMERALD_LIGHT, AppColors.SURFACE_CARD);
    }

    public ManorProgressBar(Color fillColor, Color bgColor) {
        this.fillColor = fillColor;
        this.bgColor   = bgColor;
        setOpaque(false);
        setPreferredSize(new Dimension(200, 18));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();

        // Background track
        g2.setColor(bgColor);
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, arcSize, arcSize));

        // Fill
        if (progress > 0) {
            int fillW = Math.max(arcSize, (int)(w * Math.min(1f, progress)));
            GradientPaint gp = new GradientPaint(0, 0, AppColors.lighten(fillColor, 0.2f),
                                                 0, h, fillColor);
            g2.setPaint(gp);
            g2.fill(new RoundRectangle2D.Float(0, 0, fillW, h, arcSize, arcSize));
        }

        // Label
        if (!label.isEmpty()) {
            g2.setFont(AppFonts.bodySmall());
            g2.setColor(AppColors.TEXT_PRIMARY);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (w - fm.stringWidth(label)) / 2;
            int ty = (h + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(label, tx, ty);
        }

        g2.dispose();
    }

    public void setProgress(float p) {
        this.progress = Math.max(0f, Math.min(1f, p));
        repaint();
    }

    public void setProgress(int current, int max) {
        if (max <= 0) return;
        this.progress = (float) current / max;
        this.label    = current + "/" + max;
        repaint();
    }

    public void setLabel(String label) { this.label = label; repaint(); }
    public void setFillColor(Color c)  { this.fillColor = c; repaint(); }
}
