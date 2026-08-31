package com.mergemanor.ui.components;

import com.mergemanor.util.GameIconRenderer;
import javax.swing.*;
import java.awt.*;

public class VectorIconLabel extends JLabel {
    private GameIconRenderer.IconType iconType;
    private Color iconColor;
    private int iconSize = 16;
    private int gap = 6;

    public VectorIconLabel(String text, GameIconRenderer.IconType iconType, Color iconColor) {
        super(text);
        this.iconType = iconType;
        this.iconColor = iconColor;
    }

    public void setIconType(GameIconRenderer.IconType iconType) {
        this.iconType = iconType;
        repaint();
    }

    public void setIconColor(Color color) {
        this.iconColor = color;
        repaint();
    }

    public void setIconSize(int size) {
        this.iconSize = size;
        repaint();
    }

    public void setGap(int gap) {
        this.gap = gap;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        
        FontMetrics fm = g2.getFontMetrics(getFont());
        String text = getText();
        int textW = fm.stringWidth(text);
        int textH = fm.getAscent() - fm.getDescent();
        
        int totalW = (iconType != GameIconRenderer.IconType.NONE) ? (iconSize + gap + textW) : textW;
        int startX = 0;
        
        if (getHorizontalAlignment() == SwingConstants.CENTER) {
            startX = (w - totalW) / 2;
        } else if (getHorizontalAlignment() == SwingConstants.RIGHT) {
            startX = w - totalW;
        }
        
        if (iconType != GameIconRenderer.IconType.NONE) {
            GameIconRenderer.drawIcon(g2, iconType, startX, (h - iconSize) / 2, iconSize, iconColor != null ? iconColor : getForeground());
            g2.setColor(getForeground());
            g2.setFont(getFont());
            g2.drawString(text, startX + iconSize + gap, (h + textH) / 2 - 1);
        } else {
            g2.setColor(getForeground());
            g2.setFont(getFont());
            g2.drawString(text, startX, (h + textH) / 2 - 1);
        }
        
        g2.dispose();
    }
    
    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        FontMetrics fm = getFontMetrics(getFont());
        int textW = fm.stringWidth(getText());
        int totalW = (iconType != GameIconRenderer.IconType.NONE) ? (iconSize + gap + textW) : textW;
        return new Dimension(totalW + getInsets().left + getInsets().right, Math.max(d.height, iconSize + getInsets().top + getInsets().bottom));
    }
}
