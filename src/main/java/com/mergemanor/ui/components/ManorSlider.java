package com.mergemanor.ui.components;

import com.mergemanor.util.AppColors;
import javax.swing.*;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.*;

public class ManorSlider extends JSlider {
    public ManorSlider(int min, int max, int value) {
        super(min, max, value);
        setOpaque(false);
        setUI(new BasicSliderUI(this) {
            @Override
            public void paintTrack(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                int trackY = trackRect.y + (trackRect.height - 6) / 2;
                int trackW = trackRect.width;
                
                // Draw background track
                g2.setColor(AppColors.SURFACE);
                g2.fillRoundRect(trackRect.x, trackY, trackW, 6, 6, 6);
                
                // Draw active filled track
                int thumbX = thumbRect.x + thumbRect.width / 2;
                int filledW = thumbX - trackRect.x;
                g2.setColor(AppColors.GOLD);
                g2.fillRoundRect(trackRect.x, trackY, filledW, 6, 6, 6);
                
                g2.dispose();
            }

            @Override
            public void paintThumb(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                int cx = thumbRect.x + thumbRect.width / 2;
                int cy = thumbRect.y + thumbRect.height / 2;
                int r = 8;
                
                // Thumb shadow
                g2.setColor(new Color(0, 0, 0, 80));
                g2.fillOval(cx - r + 1, cy - r + 1, r * 2, r * 2);
                
                // Thumb circle
                g2.setColor(AppColors.GOLD_LIGHT);
                g2.fillOval(cx - r, cy - r, r * 2, r * 2);
                
                // Thumb border
                g2.setColor(AppColors.GOLD_DARK);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(cx - r, cy - r, r * 2, r * 2);
                
                g2.dispose();
            }
            
            @Override
            public void paintFocus(Graphics g) {
                // Do nothing to remove dotted focus lines
            }
            
            @Override
            protected Dimension getThumbSize() {
                return new Dimension(20, 20);
            }
        });
    }
}
