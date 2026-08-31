package com.mergemanor.assets;

import com.mergemanor.model.Item;
import com.mergemanor.model.ItemFamily;
import com.mergemanor.util.AppColors;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Generates programmatic item artwork.
 * Each item gets a unique illustrated icon with family-appropriate colors,
 * tier-appropriate complexity, and distinctive shape.
 * No external image files required.
 */
public final class AssetManager {

    private static final Map<String, BufferedImage> cache = new HashMap<>();

    private AssetManager() {}

    /**
     * Returns a rendered item icon at the requested size.
     * Cached by itemId + size.
     */
    public static BufferedImage getItemIcon(Item item, int size) {
        String key = item.getId() + "_" + size;
        return cache.computeIfAbsent(key, k -> renderItemIcon(item, size));
    }

    /**
     * Returns a stage background gradient image.
     */
    public static BufferedImage getStageBackground(int stageNum, int width, int height) {
        String key = "bg_" + stageNum + "_" + width + "_" + height;
        return cache.computeIfAbsent(key, k -> renderStageBackground(stageNum, width, height));
    }

    // ─── Item icon renderer ───────────────────────────────────────────────────

    private static BufferedImage renderItemIcon(Item item, int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int tier = item.getTier();
        Color[] familyColors = getFamilyColors(item.getFamily());
        Color baseColor  = familyColors[0];
        Color accentColor = familyColors[1];

        // 1. Draw a soft, blurred shadow under the vector object itself (cast directly onto the board cell!)
        g.setColor(new Color(0, 0, 0, 75));
        // Offset the shadow slightly down and right for 3D depth
        g.translate(size * 0.05f, size * 0.07f);
        drawItemVector(g, item.getFamily(), tier, size, baseColor, accentColor);
        g.translate(-size * 0.05f, -size * 0.07f);

        // 2. Max tier glowing halo behind the item
        if (item.isMaxTier()) {
            Graphics2D gGlow = (Graphics2D) g.create();
            gGlow.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float[] fractions = {0.0f, 0.7f, 1.0f};
            Color[] colors = {
                AppColors.withAlpha(AppColors.GOLD, 100),
                AppColors.withAlpha(AppColors.GOLD, 30),
                new Color(0, 0, 0, 0)
            };
            java.awt.geom.Point2D centerPt = new java.awt.geom.Point2D.Float(size / 2f, size / 2f);
            RadialGradientPaint rgb = new RadialGradientPaint(centerPt, size * 0.45f, fractions, colors);
            gGlow.setPaint(rgb);
            gGlow.fillOval(0, 0, size, size);
            gGlow.dispose();
        }

        // 3. Draw the vector item icon itself
        drawItemVector(g, item.getFamily(), tier, size, baseColor, accentColor);

        // 4. Advanced 3D Shading & Specular Gloss (masked to the item shape to make ALL items look 3D/Blender-like!)
        Graphics2D gGloss = (Graphics2D) g.create();
        gGloss.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gGloss.setComposite(AlphaComposite.SrcAtop); // Mask to vector bounds!
        
        // A. Bottom-right dark shading for volume / depth
        gGloss.setPaint(new GradientPaint(
            size * 0.25f, size * 0.25f, new Color(0, 0, 0, 0),
            size * 0.8f, size * 0.8f, new Color(0, 0, 0, 95)
        ));
        gGloss.fillRect(0, 0, size, size);
        
        // B. Top-left light sheen for specular gloss reflection
        gGloss.setPaint(new GradientPaint(
            size * 0.2f, size * 0.2f, new Color(255, 255, 255, 130),
            size * 0.5f, size * 0.5f, new Color(255, 255, 255, 0)
        ));
        gGloss.fillRect(0, 0, size, size);

        // C. Rim light border inside the shape bounds
        gGloss.setStroke(new BasicStroke(1.5f));
        gGloss.setPaint(new GradientPaint(
            size * 0.2f, size * 0.2f, new Color(255, 255, 255, 140),
            size * 0.7f, size * 0.7f, new Color(255, 255, 255, 0)
        ));
        gGloss.drawOval((int)(size * 0.15f), (int)(size * 0.15f), (int)(size * 0.7f), (int)(size * 0.7f));
        
        gGloss.dispose();

        // 5. Global Glass Dome Glossy Sheen Overlay (adds a glossy button/bead filter over the entire icon size)
        Graphics2D gGlass = (Graphics2D) g.create();
        gGlass.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        float hSize = size * 0.65f;
        gGlass.setPaint(new GradientPaint(
            size * 0.25f, size * 0.22f, new Color(255, 255, 255, 95),
            size * 0.4f, size * 0.38f, new Color(255, 255, 255, 0)
        ));
        gGlass.fill(new Ellipse2D.Float(size * 0.22f, size * 0.18f, hSize, hSize * 0.32f));
        gGlass.dispose();

        g.dispose();
        return img;
    }

    private static void drawItemVector(Graphics2D g, ItemFamily family, int tier, int size, Color baseColor, Color accentColor) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        
        float fSize = (float) size;
        float center = fSize / 2f;
        float r = fSize / 4f;
        
        g2.setStroke(new BasicStroke(Math.max(2.0f, fSize * 0.03f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        
        switch (family) {
            case WOOD -> {
                if (tier == 1) { // Twig
                    // 3D Shadow stroke under the twig
                    g2.setStroke(new BasicStroke(fSize * 0.08f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.setColor(new Color(0x3E2723));
                    g2.draw(new Line2D.Float(center - r + 1, center + r + 2, center + r + 1, center - r + 2));
                    
                    // Main twig
                    g2.setPaint(new GradientPaint(center - r, center + r, new Color(0x6D4C41), center + r, center - r, new Color(0x8D6E63)));
                    g2.setStroke(new BasicStroke(fSize * 0.06f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Line2D.Float(center - r, center + r, center + r, center - r));
                    
                    // Side branch
                    g2.setStroke(new BasicStroke(fSize * 0.04f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Line2D.Float(center, center, center + r * 0.5f, center + r * 0.2f));
                    
                    // Specular highlight on twig
                    g2.setStroke(new BasicStroke(fSize * 0.015f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.setColor(new Color(255, 255, 255, 140));
                    g2.draw(new Line2D.Float(center - r * 0.7f, center + r * 0.7f - 1, center + r * 0.7f, center - r * 0.7f - 1));
                    
                    // Leaves with shiny highlights
                    g2.setPaint(new GradientPaint(center + r * 0.5f, center - r * 0.5f, new Color(0xA5D6A7), center + r, center - r, new Color(0x1B5E20)));
                    g2.fill(new Ellipse2D.Float(center + r * 0.5f - 4, center - r * 0.5f - 4, fSize * 0.18f, fSize * 0.1f));
                    g2.setColor(new Color(255, 255, 255, 160));
                    g2.fill(new Ellipse2D.Float(center + r * 0.55f, center - r * 0.45f, 4, 2));
                    
                    g2.setPaint(new GradientPaint(center + r * 0.3f, center + r * 0.2f, new Color(0xC8E6C9), center + r * 0.7f, center + r * 0.4f, new Color(0x2E7D32)));
                    g2.fill(new Ellipse2D.Float(center + r * 0.3f - 2, center + r * 0.2f - 2, fSize * 0.15f, fSize * 0.09f));
                    g2.setColor(new Color(255, 255, 255, 160));
                    g2.fill(new Ellipse2D.Float(center + r * 0.33f, center + r * 0.22f, 3, 2));
                } else if (tier == 2) { // Branch
                    // 3D Shadow stroke under the main branch
                    g2.setStroke(new BasicStroke(fSize * 0.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.setColor(new Color(0x271714));
                    g2.draw(new Line2D.Float(center - r + 1, center + r + 2, center + r * 0.8f + 1, center - r * 0.8f + 2));

                    // Main branch
                    g2.setStroke(new BasicStroke(fSize * 0.08f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.setPaint(new GradientPaint(center - r, center + r, new Color(0x4E342E), center + r, center - r, new Color(0x7D5648)));
                    g2.draw(new Line2D.Float(center - r, center + r, center + r * 0.8f, center - r * 0.8f));
                    
                    // Side branches
                    g2.setStroke(new BasicStroke(fSize * 0.05f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Line2D.Float(center - r * 0.2f, center + r * 0.2f, center - r * 0.6f, center - r * 0.2f));
                    g2.draw(new Line2D.Float(center + r * 0.2f, center - r * 0.2f, center + r * 0.7f, center + r * 0.2f));
                    
                    // Specular highlight on wood
                    g2.setStroke(new BasicStroke(fSize * 0.02f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.setColor(new Color(255, 255, 255, 120));
                    g2.draw(new Line2D.Float(center - r * 0.7f, center + r * 0.7f - 1, center + r * 0.6f, center - r * 0.6f - 1));

                    // Outer cuts
                    g2.setColor(new Color(0xD7CCC8));
                    g2.fill(new Ellipse2D.Float(center - r - 2, center + r - 2, 6, 6));
                    
                    // Leaves with shiny highlights
                    g2.setPaint(new GradientPaint(center + r * 0.5f, center - r * 0.9f, new Color(0x81C784), center + r * 0.9f, center - r * 0.6f, new Color(0x1B5E20)));
                    g2.fill(new Ellipse2D.Float(center + r * 0.5f, center - r * 0.9f, 14, 9));
                    g2.setColor(new Color(255, 255, 255, 150));
                    g2.fill(new Ellipse2D.Float(center + r * 0.55f, center - r * 0.85f, 4, 2));

                    g2.setPaint(new GradientPaint(center - r * 0.8f, center - r * 0.4f, new Color(0xA5D6A7), center - r * 0.5f, center - r * 0.1f, new Color(0x2E7D32)));
                    g2.fill(new Ellipse2D.Float(center - r * 0.8f, center - r * 0.4f, 12, 8));
                    g2.setColor(new Color(255, 255, 255, 150));
                    g2.fill(new Ellipse2D.Float(center - r * 0.75f, center - r * 0.35f, 3, 2));

                    g2.setPaint(new GradientPaint(center + r * 0.5f, center + r * 0.1f, new Color(0xC8E6C9), center + r * 0.8f, center + r * 0.4f, new Color(0x388E3C)));
                    g2.fill(new Ellipse2D.Float(center + r * 0.5f, center + r * 0.1f, 13, 8));
                    g2.setColor(new Color(255, 255, 255, 150));
                    g2.fill(new Ellipse2D.Float(center + r * 0.55f, center + r * 0.15f, 4, 2));
                } else if (tier == 3) { // Plank
                    g2.setPaint(new GradientPaint(center - r - 6, center - r * 0.6f, new Color(0x8D6E63), center + r + 6, center + r * 0.6f, new Color(0x3E2723)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 8, center - r * 0.6f, r * 2 + 16, r * 1.2f, 8, 8));
                    g2.setColor(new Color(0x271714));
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new RoundRectangle2D.Float(center - r - 8, center - r * 0.6f, r * 2 + 16, r * 1.2f, 8, 8));
                    g2.setColor(new Color(0x3E2723));
                    g2.setStroke(new BasicStroke(1.5f));
                    Path2D.Float grain = new Path2D.Float();
                    grain.moveTo(center - r - 4, center - r * 0.2f);
                    grain.quadTo(center, center - r * 0.3f, center + r + 4, center - r * 0.1f);
                    grain.moveTo(center - r - 4, center + r * 0.2f);
                    grain.quadTo(center - r * 0.2f, center + r * 0.1f, center + r + 4, center + r * 0.3f);
                    g2.draw(grain);
                    g2.setPaint(new GradientPaint(0, 0, Color.WHITE, 0, fSize, new Color(0x90A4AE)));
                    g2.fill(new Ellipse2D.Float(center - r - 3, center - r * 0.3f, 6, 6));
                    g2.fill(new Ellipse2D.Float(center + r - 3, center + r * 0.2f, 6, 6));
                    g2.setColor(new Color(0x37474F));
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(new Line2D.Float(center - r - 2, center - r * 0.3f + 3, center - r + 2, center - r * 0.3f + 3));
                    g2.draw(new Line2D.Float(center + r - 2, center + r * 0.2f + 3, center + r + 2, center + r * 0.2f + 3));
                } else if (tier == 4) { // Beam
                    g2.setPaint(new GradientPaint(center - r, center, new Color(0x6D4C41), center, center + r, new Color(0x271714)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 8, center + 2, r * 1.5f, r * 0.8f, 6, 6));
                    g2.setColor(new Color(0x1B0E0B));
                    g2.draw(new RoundRectangle2D.Float(center - r - 8, center + 2, r * 1.5f, r * 0.8f, 6, 6));
                    g2.setPaint(new GradientPaint(center, center, new Color(0x5D4037), center + r, center + r, new Color(0x1B0E0B)));
                    g2.fill(new RoundRectangle2D.Float(center - 2, center + 2, r * 1.5f, r * 0.8f, 6, 6));
                    g2.setColor(new Color(0x1B0E0B));
                    g2.draw(new RoundRectangle2D.Float(center - 2, center + 2, r * 1.5f, r * 0.8f, 6, 6));
                    g2.setPaint(new GradientPaint(center - r * 0.7f, center - r * 0.7f, new Color(0x7D5648), center + r * 0.7f, center + 2, new Color(0x3E2723)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 2, center - r * 0.7f, r * 2 + 4, r * 0.8f, 6, 6));
                    g2.setColor(new Color(0x271714));
                    g2.draw(new RoundRectangle2D.Float(center - r - 2, center - r * 0.7f, r * 2 + 4, r * 0.8f, 6, 6));
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD_DARK));
                    g2.setStroke(new BasicStroke(3.5f));
                    g2.draw(new Line2D.Float(center - r * 0.4f, center - r * 0.7f, center - r * 0.4f, center + r - 2));
                    g2.draw(new Line2D.Float(center + r * 0.4f, center - r * 0.7f, center + r * 0.4f, center + r - 2));
                } else { // Cabinet
                    g2.setPaint(new GradientPaint(center - r, center - r - 6, new Color(0x5D4037), center + r, center + r + 6, new Color(0x1B0E0B)));
                    g2.fill(new RoundRectangle2D.Float(center - r, center - r - 6, r * 2, r * 2 + 12, 6, 6));
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD_DARK));
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new RoundRectangle2D.Float(center - r + 3, center - r - 3, r - 5, r * 2 + 6, 4, 4));
                    g2.draw(new RoundRectangle2D.Float(center + 2, center - r - 3, r - 5, r * 2 + 6, 4, 4));
                    g2.draw(new RoundRectangle2D.Float(center - r, center - r - 6, r * 2, r * 2 + 12, 6, 6));
                    g2.setPaint(new GradientPaint(0, 0, Color.WHITE, 0, fSize, AppColors.GOLD));
                    g2.fill(new RoundRectangle2D.Float(center - 5, center - 6, 3, 12, 2, 2));
                    g2.fill(new RoundRectangle2D.Float(center + 2, center - 6, 3, 12, 2, 2));
                }
            }
            case GARDEN -> {
                if (tier == 1) { // Seed
                    // 3D textured soil mound
                    g2.setPaint(new GradientPaint(center - r, center + r * 0.4f, new Color(0x4E342E), center + r, center + r, new Color(0x271714)));
                    g2.fill(new Arc2D.Float(center - r - 4, center, r * 2 + 8, r, 0, 180, Arc2D.CHORD));
                    
                    // Dark soil shading
                    g2.setColor(new Color(0x1B0E0B));
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.draw(new Arc2D.Float(center - r - 4, center, r * 2 + 8, r, 0, 180, Arc2D.CHORD));
                    
                    // Tiny 3D soil details
                    g2.setColor(new Color(0x5D4037));
                    g2.fill(new Ellipse2D.Float(center - r + 3, center + r * 0.2f, 4, 2));
                    g2.fill(new Ellipse2D.Float(center + r - 8, center + r * 0.3f, 3, 2));
                    g2.fill(new Ellipse2D.Float(center - 2, center + r * 0.4f, 3, 4));
                    
                    // High-quality green sprout with 3D gradients and shine
                    g2.setPaint(new GradientPaint(center, center - r * 0.8f, new Color(0xC8E6C9), center, center + 4, new Color(0x1B5E20)));
                    Path2D.Float sprout = new Path2D.Float();
                    sprout.moveTo(center, center + 4);
                    sprout.quadTo(center - r * 0.35f, center - r * 0.3f, center, center - r * 0.8f);
                    sprout.quadTo(center + r * 0.45f, center - r * 0.4f, center, center + 4);
                    sprout.closePath();
                    g2.fill(sprout);
                    
                    // Sprout inner vein
                    g2.setColor(new Color(0x81C784));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new Line2D.Float(center - 0.5f, center + 2, center, center - r * 0.5f));
                    
                    // Sprout glossy highlight
                    g2.setColor(new Color(255, 255, 255, 180));
                    g2.fill(new Ellipse2D.Float(center - r * 0.1f, center - r * 0.65f, 3, 8));
                } else if (tier == 2) { // Sprout
                    g2.setPaint(new GradientPaint(center - r * 0.7f, center, new Color(0xFFAB91), center + r * 0.7f, center + r * 0.9f, new Color(0xD84315)));
                    Path2D.Float pot = new Path2D.Float();
                    pot.moveTo(center - r * 0.6f, center);
                    pot.lineTo(center + r * 0.6f, center);
                    pot.lineTo(center + r * 0.45f, center + r * 0.9f);
                    pot.lineTo(center - r * 0.45f, center + r * 0.9f);
                    pot.closePath();
                    g2.fill(pot);
                    g2.setPaint(new GradientPaint(center - r * 0.7f, center - 4, new Color(0xFFB9A2), center + r * 0.7f, center, new Color(0xBF360C)));
                    g2.fill(new RoundRectangle2D.Float(center - r * 0.7f, center - 4, r * 1.4f, 6, 2, 2));
                    g2.setColor(new Color(0x3E2723));
                    g2.fill(new Ellipse2D.Float(center - r * 0.6f, center - 2, r * 1.2f, 3));
                    g2.setStroke(new BasicStroke(fSize * 0.05f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.setPaint(new GradientPaint(center, center - r * 0.9f, new Color(0x81C784), center, center, new Color(0x2E7D32)));
                    Path2D.Float stem = new Path2D.Float();
                    stem.moveTo(center, center);
                    stem.quadTo(center - r * 0.3f, center - r * 0.5f, center - r * 0.1f, center - r * 0.9f);
                    g2.draw(stem);
                    g2.fill(new Ellipse2D.Float(center - r * 0.6f, center - r * 0.6f, 12, 7));
                    g2.fill(new Ellipse2D.Float(center, center - r * 0.9f, 10, 6));
                } else if (tier == 3) { // Flower
                    g2.setPaint(new GradientPaint(center - r, center - r, new Color(0xF8BBD0), center + r, center + r, new Color(0xC2185B)));
                    for (int i = 0; i < 6; i++) {
                        double angle = i * Math.PI / 3;
                        float px = center + (r * 0.7f * (float)Math.cos(angle));
                        float py = center + (r * 0.7f * (float)Math.sin(angle));
                        g2.fill(new Ellipse2D.Float(px - r * 0.4f, py - r * 0.4f, r * 0.8f, r * 0.8f));
                    }
                    g2.setColor(new Color(0x88, 0x0E, 0x4F, 80));
                    g2.fill(new Ellipse2D.Float(center - r * 0.45f, center - r * 0.45f, r * 0.9f, r * 0.9f));
                    g2.setPaint(new GradientPaint(center - r * 0.35f, center - r * 0.35f, new Color(0xFFF9C4), center + r * 0.35f, center + r * 0.35f, new Color(0xFBC02D)));
                    g2.fill(new Ellipse2D.Float(center - r * 0.35f, center - r * 0.35f, r * 0.7f, r * 0.7f));
                } else if (tier == 4) { // Bouquet
                    g2.setPaint(new GradientPaint(center - 10, center + r * 0.5f, new Color(0xFF8A80), center + 10, center + r * 0.9f, new Color(0xD50000)));
                    Path2D.Float ribbonTails = new Path2D.Float();
                    ribbonTails.moveTo(center - 4, center + r * 0.4f);
                    ribbonTails.lineTo(center - 12, center + r * 0.9f);
                    ribbonTails.lineTo(center - 2, center + r * 0.7f);
                    ribbonTails.lineTo(center + 6, center + r * 0.9f);
                    ribbonTails.lineTo(center + 2, center + r * 0.4f);
                    ribbonTails.closePath();
                    g2.fill(ribbonTails);
                    g2.setColor(new Color(0x1B5E20));
                    g2.setStroke(new BasicStroke(3f));
                    g2.draw(new Line2D.Float(center, center + r * 0.7f, center - r * 0.4f, center));
                    g2.draw(new Line2D.Float(center, center + r * 0.7f, center + r * 0.4f, center));
                    g2.draw(new Line2D.Float(center, center + r * 0.7f, center, center - r * 0.2f));
                    g2.setPaint(new GradientPaint(center - 12, center + r * 0.3f, new Color(0xFF8A80), center + 12, center + r * 0.3f + 8, new Color(0xD50000)));
                    g2.fill(new RoundRectangle2D.Float(center - 12, center + r * 0.3f, 24, 8, 3, 3));
                    g2.setPaint(new GradientPaint(center - r * 0.5f, center - r * 0.2f, new Color(0xFF8A65), center - r * 0.2f, center + r * 0.1f, new Color(0xD84315)));
                    g2.fill(new Ellipse2D.Float(center - r * 0.6f - 2, center - r * 0.3f, 15, 15));
                    g2.setPaint(new GradientPaint(center + r * 0.2f, center - r * 0.2f, new Color(0xF48FB1), center + r * 0.5f, center + r * 0.1f, new Color(0xAD1457)));
                    g2.fill(new Ellipse2D.Float(center + r * 0.2f - 2, center - r * 0.3f, 15, 15));
                    g2.setPaint(new GradientPaint(center - r * 0.2f, center - r * 0.6f, new Color(0xFFD54F), center + r * 0.2f, center - r * 0.2f, new Color(0xFF8F00)));
                    g2.fill(new Ellipse2D.Float(center - r * 0.3f, center - r * 0.7f, 18, 18));
                } else { // Planter Garden
                    g2.setPaint(new GradientPaint(center - r, center, new Color(0x8D6E63), center + r, center + r * 0.8f, new Color(0x3E2723)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 6, center, r * 2 + 12, r * 0.8f, 4, 4));
                    g2.setColor(new Color(0x271714));
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new RoundRectangle2D.Float(center - r - 6, center, r * 2 + 12, r * 0.8f, 4, 4));
                    g2.setPaint(new GradientPaint(center - r, center - r * 0.7f, new Color(0x81C784), center + r, center, new Color(0x1B5E20)));
                    g2.fill(new Ellipse2D.Float(center - r - 4, center - r * 0.4f, r * 0.8f, r * 0.8f));
                    g2.fill(new Ellipse2D.Float(center + r * 0.2f, center - r * 0.4f, r * 0.8f, r * 0.8f));
                    g2.fill(new Ellipse2D.Float(center - r * 0.4f, center - r * 0.6f, r * 0.9f, r * 0.8f));
                    g2.setColor(new Color(0xE53935));
                    g2.fill(new Ellipse2D.Float(center - r * 0.5f, center - r * 0.2f, 6, 6));
                    g2.setColor(new Color(0xFFB300));
                    g2.fill(new Ellipse2D.Float(center, center - r * 0.4f, 6, 6));
                    g2.setColor(new Color(0x8E24AA));
                    g2.fill(new Ellipse2D.Float(center + r * 0.3f, center - r * 0.2f, 6, 6));
                }
            }
            case KITCHEN -> {
                if (tier == 1) { // Cup
                    g2.setPaint(new GradientPaint(center - r, center, new Color(0x29B6F6), center + r, center + r, new Color(0x01579B)));
                    g2.fill(new RoundRectangle2D.Float(center - r, center - r/4, r * 2 - 4, r * 0.8f, 8, 8));
                    g2.setStroke(new BasicStroke(2f));
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.draw(new RoundRectangle2D.Float(center - r, center - r/4, r * 2 - 4, r * 0.8f, 8, 8));
                    g2.setStroke(new BasicStroke(3f));
                    g2.draw(new Arc2D.Float(center + r - 8, center - r/8, 12, 12, 270, 180, Arc2D.OPEN));
                    g2.setColor(new Color(0x3E2723));
                    g2.fill(new Ellipse2D.Float(center - r + 3, center - r/4 - 1, r * 2 - 10, 4));
                } else if (tier == 2) { // Teapot
                    g2.setPaint(new GradientPaint(center - r, center - r/3, new Color(0x26A69A), center + r, center + r, new Color(0x004D40)));
                    g2.fill(new Ellipse2D.Float(center - r, center - r/3, r * 2, r * 1.1f));
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.draw(new Ellipse2D.Float(center - r, center - r/3, r * 2, r * 1.1f));
                    g2.setStroke(new BasicStroke(4.5f));
                    g2.draw(new Arc2D.Float(center + r/2, center - r/2, 18, 18, 270, 180, Arc2D.OPEN));
                    Path2D.Float spout = new Path2D.Float();
                    spout.moveTo(center - r + 4, center + r/6);
                    spout.quadTo(center - r - 12, center - r/4, center - r - 16, center - r/3);
                    spout.lineTo(center - r - 14, center - r/3 - 4);
                    spout.quadTo(center - r - 8, center - r/4, center - r + 8, center + r/12);
                    spout.closePath();
                    g2.fill(spout);
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.fill(new Ellipse2D.Float(center - 5, center - r/3 - 6, 10, 10));
                } else if (tier == 3) { // Basket
                    g2.setPaint(new GradientPaint(center - r, center - r/3, new Color(0xE0D0C0), center + r, center + r, new Color(0x8D6E63)));
                    g2.fill(new Arc2D.Float(center - r, center - r/3, r * 2, r * 1.3f, 180, 180, Arc2D.CHORD));
                    g2.setColor(new Color(0x5D4037));
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new Arc2D.Float(center - r, center - r/3, r * 2, r * 1.3f, 180, 180, Arc2D.CHORD));
                    g2.draw(new Line2D.Float(center - r + 4, center + r/6, center + r - 4, center + r/6));
                    g2.draw(new Line2D.Float(center - r + 12, center + r/3, center + r - 12, center + r/3));
                    g2.setStroke(new BasicStroke(3.5f));
                    g2.draw(new Arc2D.Float(center - r, center - r/3 - 10, r * 2, r, 0, 180, Arc2D.OPEN));
                    g2.setPaint(new GradientPaint(center - r, center - r/3, new Color(0xE53935), center + r, center, new Color(0xB71C1C)));
                    g2.fillRect((int)(center - r + 8), (int)(center - r/3 - 1), (int)(r * 2 - 16), 5);
                } else if (tier == 4) { // Pantry Cabinet
                    g2.setPaint(new GradientPaint(center - r, center - r, new Color(0xA1887F), center + r, center + r, new Color(0x4E342E)));
                    g2.fill(new RoundRectangle2D.Float(center - r, center - r, r * 2, r * 2, 6, 6));
                    g2.setColor(new Color(0x271714));
                    g2.draw(new RoundRectangle2D.Float(center - r, center - r, r * 2, r * 2, 6, 6));
                    g2.drawLine((int)(center - r), (int)center, (int)(center + r), (int)center);
                    g2.setPaint(new GradientPaint(0, 0, new Color(0xFFB74D), 10, 14, new Color(0xE65100)));
                    g2.fill(new RoundRectangle2D.Float(center - r + 6, center - r + 6, 11, 14, 2, 2));
                    g2.setPaint(new GradientPaint(0, 0, new Color(0x64B5F6), 10, 14, new Color(0x0D47A1)));
                    g2.fill(new RoundRectangle2D.Float(center + 4, center - r + 6, 11, 14, 2, 2));
                    g2.setPaint(new GradientPaint(0, 0, new Color(0x81C784), 10, 14, new Color(0x1B5E20)));
                    g2.fill(new RoundRectangle2D.Float(center - r + 10, center + 6, 11, 14, 2, 2));
                } else { // Feast Tray
                    g2.setPaint(new GradientPaint(center - r, center, new Color(0xE0E0E0), center + r, center + r, new Color(0x78909C)));
                    g2.fill(new Ellipse2D.Float(center - r - 8, center + r/6, r * 2 + 16, r/2));
                    g2.setPaint(new GradientPaint(center - r, center - r/2, Color.WHITE, center + r, center + r, new Color(0x9E9E9E)));
                    g2.fill(new Arc2D.Float(center - r - 4, center - r/2, r * 2 + 8, r * 1.3f, 180, 180, Arc2D.CHORD));
                    g2.setColor(new Color(0x757575));
                    g2.draw(new Arc2D.Float(center - r - 4, center - r/2, r * 2 + 8, r * 1.3f, 180, 180, Arc2D.CHORD));
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.draw(new Ellipse2D.Float(center - 5, center - r/2 - 7, 10, 10));
                }
            }
            case WORKSHOP -> {
                if (tier == 1) { // Nail
                    g2.setPaint(new GradientPaint(center, center - r, new Color(0xCFD8DC), center, center + r, new Color(0x455A64)));
                    g2.setStroke(new BasicStroke(4.5f));
                    g2.draw(new Line2D.Float(center, center - r, center, center + r - 4));
                    g2.setPaint(new GradientPaint(center - 8, center - r, Color.WHITE, center + 8, center - r, new Color(0x37474F)));
                    g2.fill(new RoundRectangle2D.Float(center - 8, center - r - 2, 16, 5, 2, 2));
                } else if (tier == 2) { // Hammer
                    g2.setPaint(new GradientPaint(center - r, center + r, new Color(0x8D6E63), center, center, new Color(0x5D4037)));
                    g2.setStroke(new BasicStroke(5.5f));
                    g2.draw(new Line2D.Float(center - r/2, center + r, center + r/4, center - r/4));
                    g2.setPaint(new GradientPaint(center, center - r, Color.WHITE, center + r, center, new Color(0x263238)));
                    g2.setStroke(new BasicStroke(8.5f));
                    g2.draw(new Line2D.Float(center + r/4 - 7, center - r/4 - 2, center + r/4 + 7, center - r/4 + 2));
                } else if (tier == 3) { // Toolbox
                    g2.setPaint(new GradientPaint(center - r, center - r/3, new Color(0xEF5350), center + r, center + r, new Color(0xB71C1C)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 2, center - r/3, r * 2 + 4, r, 6, 6));
                    g2.setColor(new Color(0x7F0000));
                    g2.draw(new RoundRectangle2D.Float(center - r - 2, center - r/3, r * 2 + 4, r, 6, 6));
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.fill(new RoundRectangle2D.Float(center - 4, center - 2, 8, 8, 2, 2));
                } else if (tier == 4) { // Workbench
                    g2.setPaint(new GradientPaint(center - r, center, new Color(0x795548), center + r, center + r, new Color(0x3E2723)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 6, center - r/4, r * 2 + 12, r/2, 4, 4));
                    g2.setColor(new Color(0x271714));
                    g2.setStroke(new BasicStroke(3f));
                    g2.draw(new Line2D.Float(center - r, center + r/4, center - r, center + r));
                    g2.draw(new Line2D.Float(center + r, center + r/4, center + r, center + r));
                    g2.setPaint(new GradientPaint(center - 10, center - r/2, Color.WHITE, center + 10, center, new Color(0x607D8B)));
                    g2.fill(new Ellipse2D.Float(center - 10, center - r/2, 20, 20));
                } else { // Smelting Forge
                    g2.setPaint(new GradientPaint(center - r, center - r, new Color(0x455A64), center + r, center + r, new Color(0x212121)));
                    g2.fill(new RoundRectangle2D.Float(center - r, center - r, r * 2, r * 2, 6, 6));
                    g2.setPaint(new GradientPaint(center - r/2, center - r/2, new Color(0xFF9100), center + r/2, center + r/2, new Color(0xDD2C00)));
                    g2.fill(new Ellipse2D.Float(center - r/2, center - r/2, r, r));
                    g2.setPaint(new GradientPaint(center - r/4, center - r/4, new Color(0xFFEA00), center + r/4, center + r/4, new Color(0xFF9100)));
                    g2.fill(new Ellipse2D.Float(center - r/4, center - r/4, r/2, r/2));
                }
            }
            case LIBRARY -> {
                if (tier == 1) { // Note Paper
                    g2.setPaint(new GradientPaint(center - r, center - r/2, new Color(0xFFFDE7), center + r, center + r/2, new Color(0xFFF59D)));
                    g2.fill(new RoundRectangle2D.Float(center - r, center - r/2, r * 2, r, 6, 6));
                    g2.setColor(new Color(0xFBC02D));
                    g2.draw(new RoundRectangle2D.Float(center - r, center - r/2, r * 2, r, 6, 6));
                    g2.setStroke(new BasicStroke(1f));
                    g2.setColor(new Color(0x8D6E63));
                    g2.draw(new Line2D.Float(center - r/2 - 2, center - r/6, center + r/2 + 2, center - r/6));
                    g2.draw(new Line2D.Float(center - r/2 - 2, center + r/6, center + r/2 + 2, center + r/6));
                } else if (tier == 2) { // Book
                    g2.setPaint(new GradientPaint(center - r, center - r/2, new Color(0x42A5F5), center + r, center + r, new Color(0x0D47A1)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 2, center - r/2, r * 2 + 4, r * 1.2f, 4, 4));
                    g2.setColor(new Color(0xFFFFF0));
                    g2.fill(new RoundRectangle2D.Float(center - r, center - r/2 + 2, r * 2, r * 1.2f - 4, 2, 2));
                    g2.setColor(new Color(0x0B3C8F));
                    g2.fill(new RoundRectangle2D.Float(center - r - 4, center - r/2, 4, r * 1.2f, 2, 2));
                } else if (tier == 3) { // Spell Tome
                    g2.setPaint(new GradientPaint(center - r, center - r/2, new Color(0xAB47BC), center + r, center + r, new Color(0x4A148C)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 2, center - r/2, r * 2 + 4, r * 1.3f, 6, 6));
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.draw(new Ellipse2D.Float(center - 8, center - 2, 16, 16));
                } else if (tier == 4) { // Bookcase
                    g2.setPaint(new GradientPaint(center - r, center - r, new Color(0x6D4C41), center + r, center + r, new Color(0x271714)));
                    g2.fill(new RoundRectangle2D.Float(center - r, center - r, r * 2, r * 2, 6, 6));
                    g2.setColor(new Color(0x1B0E0B));
                    g2.draw(new RoundRectangle2D.Float(center - r, center - r, r * 2, r * 2, 6, 6));
                    g2.setColor(new Color(0xC62828));
                    g2.fill(new RoundRectangle2D.Float(center - r + 4, center - r + 4, 8, r - 6, 2, 2));
                    g2.setColor(new Color(0x1565C0));
                    g2.fill(new RoundRectangle2D.Float(center - r + 14, center - r + 4, 8, r - 6, 2, 2));
                    g2.setColor(new Color(0x2E7D32));
                    g2.fill(new RoundRectangle2D.Float(center - r + 8, center + 4, 8, r - 6, 2, 2));
                } else { // Globe
                    g2.setPaint(new GradientPaint(center - r, center + r/3, new Color(0x5D4037), center + r, center + r, new Color(0x271714)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 6, center + r/3, r * 2 + 12, r/3, 4, 4));
                    g2.setPaint(new GradientPaint(center - r/2, center - r/2, new Color(0x29B6F6), center + r/2, center + r/2, new Color(0x0288D1)));
                    g2.fill(new Ellipse2D.Float(center - r/2, center - r/2 + 2, r, r));
                    g2.setColor(new Color(0x81C784));
                    g2.fill(new Ellipse2D.Float(center - 4, center - 4, 9, 9));
                    g2.fill(new Ellipse2D.Float(center + 2, center - 6, 6, 6));
                }
            }
            case GREENHOUSE -> {
                if (tier == 1) { // Root Bulb
                    g2.setPaint(new GradientPaint(center - 8, center, new Color(0xD7CCC8), center + 8, center + 10, new Color(0x8D6E63)));
                    g2.fill(new Ellipse2D.Float(center - 8, center - 2, 16, 16));
                    g2.setColor(new Color(0x4CAF50));
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new Line2D.Float(center, center - 2, center, center - 10));
                } else if (tier == 2) { // Fern Pot
                    g2.setPaint(new GradientPaint(center - 10, center + r/3, new Color(0xFF8A65), center + 10, center + r, new Color(0xD84315)));
                    Path2D.Float pot = new Path2D.Float();
                    pot.moveTo(center - 10, center + r/3);
                    pot.lineTo(center + 10, center + r/3);
                    pot.lineTo(center + 7, center + r);
                    pot.lineTo(center - 7, center + r);
                    pot.closePath();
                    g2.fill(pot);
                    g2.setPaint(new GradientPaint(center - r, center - r/2, new Color(0x81C784), center + r, center + r, new Color(0x2E7D32)));
                    g2.setStroke(new BasicStroke(2.8f));
                    g2.draw(new Arc2D.Float(center - r, center - r/2, r * 2, r * 2, 180, 95, Arc2D.OPEN));
                    g2.draw(new Arc2D.Float(center - r/2, center - r/2, r, r * 2, 180, 95, Arc2D.OPEN));
                } else if (tier == 3) { // Orchid Flower
                    g2.setPaint(new GradientPaint(center - 12, center - 12, new Color(0xE040FB), center + 12, center + 12, new Color(0x4A148C)));
                    for (int i = 0; i < 5; i++) {
                        double angle = i * 2 * Math.PI / 5;
                        float px = center + (12 * (float)Math.cos(angle));
                        float py = center - 4 + (12 * (float)Math.sin(angle));
                        g2.fill(new Ellipse2D.Float(px - 5, py - 5, 10, 10));
                    }
                    g2.setPaint(new GradientPaint(center - 8, center + r/3, new Color(0xA1887F), center + 8, center + r, new Color(0x5D4037)));
                    g2.fill(new RoundRectangle2D.Float(center - 8, center + r/3, 16, 12, 2, 2));
                } else if (tier == 4) { // Terrarium Globe
                    g2.setColor(new Color(255, 255, 255, 160));
                    g2.fill(new Ellipse2D.Float(center - r, center - r, r * 2, r * 2));
                    g2.setPaint(new GradientPaint(center - r, center, new Color(0x8D6E63), center + r, center + r, new Color(0x4E342E)));
                    g2.fill(new Arc2D.Float(center - r, center - r, r * 2, r * 2, 180, 180, Arc2D.CHORD));
                    g2.setColor(new Color(0x2E7D32));
                    g2.fill(new RoundRectangle2D.Float(center - 4, center - 6, 8, 12, 2, 2));
                    g2.setColor(new Color(0x80DEEA));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new Ellipse2D.Float(center - r, center - r, r * 2, r * 2));
                } else { // Glass Conservatory
                    g2.setColor(new Color(0x00ACC1));
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new RoundRectangle2D.Float(center - r - 4, center - r/3, r * 2 + 8, r * 1.3f, 4, 4));
                    Path2D.Float roof = new Path2D.Float();
                    roof.moveTo(center - r - 6, center - r/3);
                    roof.lineTo(center, center - r - 2);
                    roof.lineTo(center + r + 6, center - r/3);
                    roof.closePath();
                    g2.draw(roof);
                    g2.setPaint(new GradientPaint(center, center, new Color(0x81C784), center, center + r, new Color(0x1B5E20)));
                    g2.fill(new Ellipse2D.Float(center - 10, center + r/4, 20, 14));
                }
            }
            case COURTYARD -> {
                if (tier == 1) { // Pebble Stone
                    g2.setPaint(new GradientPaint(center - 14, center - 8, new Color(0xCFD8DC), center + 14, center + 8, new Color(0x37474F)));
                    g2.fill(new Ellipse2D.Float(center - 14, center - 8, 28, 18));
                    g2.setColor(new Color(0x263238));
                    g2.draw(new Ellipse2D.Float(center - 14, center - 8, 28, 18));
                    g2.setColor(Color.WHITE);
                    g2.fill(new Ellipse2D.Float(center - 8, center - 4, 4, 3));
                } else if (tier == 2) { // Water Fountain
                    g2.setPaint(new GradientPaint(center - r, center, new Color(0xE0E0E0), center + r, center + r, new Color(0x78909C)));
                    g2.fill(new RoundRectangle2D.Float(center - r, center + r/4, r * 2, r/3, 2, 2));
                    g2.fill(new RoundRectangle2D.Float(center - r/2, center - r/3, r, r/4, 2, 2));
                    g2.setColor(new Color(0x29B6F6));
                    g2.setStroke(new BasicStroke(2.8f));
                    g2.draw(new Line2D.Float(center, center - r/2, center, center - 12));
                    g2.draw(new Arc2D.Float(center - r/3, center - r/3, r * 2/3, 12, 180, 180, Arc2D.OPEN));
                } else if (tier == 3) { // Marble Statue
                    g2.setPaint(new GradientPaint(center - r, center - r, Color.WHITE, center + r, center + r, new Color(0xB0BEC5)));
                    g2.fill(new RoundRectangle2D.Float(center - r/2, center + r/4, r, r * 0.75f, 2, 2));
                    g2.fill(new Ellipse2D.Float(center - 8, center - r/2, 16, 16));
                    g2.fill(new RoundRectangle2D.Float(center - 12, center - r/4, 24, r/2, 4, 4));
                } else if (tier == 4) { // Pavilion Gazebo
                    g2.setPaint(new GradientPaint(center - r, center - r, new Color(0xECEFF1), center + r, center + r, new Color(0x546E7A)));
                    g2.fill(new Arc2D.Float(center - r, center - r, r * 2, r, 0, 180, Arc2D.CHORD));
                    g2.setColor(new Color(0x37474F));
                    g2.setStroke(new BasicStroke(2.5f));
                    g2.draw(new Line2D.Float(center - r + 4, center, center - r + 4, center + r));
                    g2.draw(new Line2D.Float(center + r - 4, center, center + r - 4, center + r));
                    g2.draw(new Line2D.Float(center, center, center, center + r));
                } else { // Stone Plaza Layout
                    g2.setPaint(new GradientPaint(center - r, center - r, new Color(0x90A4AE), center + r, center + r, new Color(0x37474F)));
                    g2.fill(new RoundRectangle2D.Float(center - r, center - r, r * 2, r * 2, 6, 6));
                    g2.setColor(new Color(0x263238));
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.draw(new RoundRectangle2D.Float(center - r, center - r, r * 2, r * 2, 6, 6));
                    g2.draw(new Line2D.Float(center, center - r, center, center + r));
                    g2.draw(new Line2D.Float(center - r, center, center + r, center));
                    g2.setPaint(new GradientPaint(center - 8, center - 8, new Color(0x81C784), center + 8, center + 8, new Color(0x2E7D32)));
                    g2.fill(new Ellipse2D.Float(center - 8, center - 8, 16, 16));
                }
            }
            case GUEST -> {
                if (tier == 1) { // Candle Stick
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.fill(new RoundRectangle2D.Float(center - 12, center + r * 2/3, 24, 4, 1, 1));
                    g2.setPaint(new GradientPaint(center - 5, center - r/3, new Color(0xFFFDE7), center + 5, center + r, new Color(0xFFF59D)));
                    g2.fill(new RoundRectangle2D.Float(center - 5, center - r/3, 10, r, 2, 2));
                    g2.setPaint(new GradientPaint(center - 3, center - r/3 - 8, new Color(0xFFEA00), center + 3, center - r/3, new Color(0xDD2C00)));
                    g2.fill(new Ellipse2D.Float(center - 3, center - r/3 - 8, 6, 9));
                } else if (tier == 2) { // Hanging Lantern
                    g2.setPaint(new GradientPaint(center - r/2, center - r/2, new Color(0xFFB74D), center + r/2, center + r/2, new Color(0xE65100)));
                    g2.fill(new RoundRectangle2D.Float(center - r/2 + 2, center - r/2 + 2, r - 4, r * 1.2f - 4, 2, 2));
                    g2.setColor(new Color(0x212121));
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.draw(new RoundRectangle2D.Float(center - r/2, center - r/2, r, r * 1.2f, 4, 4));
                } else if (tier == 3) { // Wall Sconce
                    g2.setColor(new Color(0x78909C));
                    g2.setStroke(new BasicStroke(3.2f));
                    g2.draw(new Line2D.Float(center, center + r, center, center - r/3));
                    g2.draw(new Line2D.Float(center, center - r/3, center - r/2, center - r/2));
                    g2.draw(new Line2D.Float(center, center - r/3, center + r/2, center - r/2));
                    g2.setPaint(new GradientPaint(0, 0, Color.WHITE, 0, fSize, new Color(0xFFD54F)));
                    g2.fill(new Ellipse2D.Float(center - r/2 - 5, center - r/2 - 7, 10, 10));
                    g2.fill(new Ellipse2D.Float(center + r/2 - 5, center - r/2 - 7, 10, 10));
                } else if (tier == 4) { // Crystal Chandelier
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new Line2D.Float(center, center - r, center, center));
                    g2.draw(new Arc2D.Float(center - r, center - r/2, r * 2, r, 0, 180, Arc2D.OPEN));
                    g2.setPaint(new GradientPaint(0, 0, Color.WHITE, 0, fSize, new Color(0x80DEEA)));
                    g2.fill(new Ellipse2D.Float(center - r - 3, center - r/2 - 4, 6, 9));
                    g2.fill(new Ellipse2D.Float(center + r - 3, center - r/2 - 4, 6, 9));
                    g2.fill(new Ellipse2D.Float(center - 3, center + r/6 - 4, 6, 9));
                } else { // Ballroom Pillars
                    g2.setPaint(new GradientPaint(center - r, center - r, new Color(0xD7CCC8), center + r, center + r, new Color(0x8D6E63)));
                    g2.fill(new Arc2D.Float(center - r - 4, center - r, r * 2 + 8, r * 2, 0, 180, Arc2D.CHORD));
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.fill(new RoundRectangle2D.Float(center - r, center - r/3, 8, r * 1.3f, 2, 2));
                    g2.fill(new RoundRectangle2D.Float(center + r - 8, center - r/3, 8, r * 1.3f, 2, 2));
                }
            }
            case TREASURE -> {
                if (tier == 1) { // Gold Coin
                    g2.setPaint(new GradientPaint(center - 14, center - 14, AppColors.GOLD_LIGHT, center + 14, center + 14, AppColors.GOLD_DARK));
                    g2.fill(new Ellipse2D.Float(center - 14, center - 14, 28, 28));
                    g2.setColor(new Color(0xD4A843));
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.draw(new Ellipse2D.Float(center - 10, center - 10, 20, 20));
                    g2.setPaint(new GradientPaint(center - 6, center - 6, Color.WHITE, center + 6, center + 6, AppColors.GOLD_LIGHT));
                    drawStarShape(g2, (int)center, (int)center, 6, 2);
                } else if (tier == 2) { // Glistening Gem
                    g2.setPaint(new GradientPaint(center - 14, center - 14, new Color(0x69F0AE), center + 14, center + 14, new Color(0x00C853)));
                    Path2D.Float gem = new Path2D.Float();
                    gem.moveTo(center, center - 14);
                    gem.lineTo(center + 14, center);
                    gem.lineTo(center, center + 14);
                    gem.lineTo(center - 14, center);
                    gem.closePath();
                    g2.fill(gem);
                    g2.setColor(new Color(255, 255, 255, 180));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new Line2D.Float(center, center - 14, center, center + 14));
                    g2.draw(new Line2D.Float(center - 14, center, center + 14, center));
                } else if (tier == 3) { // Golden Goblet
                    g2.setPaint(new GradientPaint(center - r, center - r, AppColors.GOLD_LIGHT, center + r, center + r, AppColors.GOLD_DARK));
                    g2.fill(new RoundRectangle2D.Float(center - 5, center, 10, r, 2, 2));
                    g2.fill(new RoundRectangle2D.Float(center - r/2 - 2, center + r - 3, r + 4, 4, 1, 1));
                    g2.fill(new Arc2D.Float(center - r/2, center - r/2 - 6, r, r, 180, 180, Arc2D.CHORD));
                    g2.fill(new RoundRectangle2D.Float(center - r/2, center - r/2 - 6, r, 3, 1, 1));
                    g2.setColor(new Color(0xD50000));
                    g2.fill(new Ellipse2D.Float(center - 3, center - 4, 6, 6));
                } else if (tier == 4) { // Royal Crown
                    g2.setPaint(new GradientPaint(center - r, center, new Color(0xE91E63), center + r, center + r, new Color(0x880E4F)));
                    g2.fill(new Arc2D.Float(center - r + 2, center - r/6, r * 2 - 4, r, 180, 180, Arc2D.CHORD));
                    g2.setPaint(new GradientPaint(center - r, center - r, AppColors.GOLD_LIGHT, center + r, center + r, AppColors.GOLD_DARK));
                    Path2D.Float crown = new Path2D.Float();
                    crown.moveTo(center - r - 2, center + r/3);
                    crown.lineTo(center - r/2, center - r/2);
                    crown.lineTo(center, center - r/6);
                    crown.lineTo(center + r/2, center - r/2);
                    crown.lineTo(center + r + 2, center + r/3);
                    crown.closePath();
                    g2.fill(crown);
                } else { // Vault Chest
                    g2.setPaint(new GradientPaint(center - r, center - r, new Color(0x90A4AE), center + r, center + r, new Color(0x263238)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 6, center - r/3, r * 2 + 12, r * 1.2f, 8, 8));
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.draw(new RoundRectangle2D.Float(center - r - 6, center - r/3, r * 2 + 12, r * 1.2f, 8, 8));
                    g2.setColor(new Color(0x111827));
                    g2.fill(new Ellipse2D.Float(center - 8, center + r/12, 16, 16));
                }
            }
            case GRAND -> {
                if (tier == 1) { // Knight Crest
                    g2.setPaint(new GradientPaint(center, center - 14, new Color(0x29B6F6), center + 12, center + 14, new Color(0x0D47A1)));
                    Path2D.Float p1 = new Path2D.Float();
                    p1.moveTo(center, center - 14);
                    p1.lineTo(center + 12, center);
                    p1.lineTo(center, center + 14);
                    p1.closePath();
                    g2.fill(p1);
                    g2.setPaint(new GradientPaint(center - 12, center - 14, new Color(0xEF5350), center, center + 14, new Color(0xB71C1C)));
                    Path2D.Float p2 = new Path2D.Float();
                    p2.moveTo(center, center - 14);
                    p2.lineTo(center - 12, center);
                    p2.lineTo(center, center + 14);
                    p2.closePath();
                    g2.fill(p2);
                    g2.setPaint(new GradientPaint(0, 0, AppColors.GOLD_LIGHT, 0, fSize, AppColors.GOLD));
                    g2.setStroke(new BasicStroke(1.8f));
                    Path2D.Float outline = new Path2D.Float();
                    outline.moveTo(center, center - 14);
                    outline.lineTo(center + 12, center);
                    outline.lineTo(center, center + 14);
                    outline.lineTo(center - 12, center);
                    outline.closePath();
                    g2.draw(outline);
                } else if (tier == 2) { // Golden Emblem Shield
                    g2.setPaint(new GradientPaint(center - 14, center - 14, AppColors.GOLD_LIGHT, center + 14, center + 14, AppColors.GOLD_DARK));
                    Path2D.Float sh = new Path2D.Float();
                    sh.moveTo(center, center - 14);
                    sh.lineTo(center + 14, center + 2);
                    sh.lineTo(center, center + 14);
                    sh.lineTo(center - 14, center + 2);
                    sh.closePath();
                    g2.fill(sh);
                    g2.setColor(Color.WHITE);
                    g2.fill(new RoundRectangle2D.Float(center - 2, center - 8, 4, 16, 1, 1));
                    g2.fill(new RoundRectangle2D.Float(center - 8, center - 2, 16, 4, 1, 1));
                } else if (tier == 3) { // Wax Seal
                    g2.setPaint(new GradientPaint(center - 12, center - 12, new Color(0xEF5350), center + 12, center + 12, new Color(0xB71C1C)));
                    g2.fill(new Ellipse2D.Float(center - 12, center - 12, 24, 24));
                    g2.setColor(new Color(0x7F0000));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new Ellipse2D.Float(center - 8, center - 8, 16, 16));
                } else if (tier == 4) { // Gold Trophy Cup
                    g2.setPaint(new GradientPaint(center - r, center - r, AppColors.GOLD_LIGHT, center + r, center + r, AppColors.GOLD_DARK));
                    g2.fill(new Arc2D.Float(center - r/2, center - r/2 - 6, r, r, 180, 180, Arc2D.CHORD));
                    g2.fill(new RoundRectangle2D.Float(center - r/2, center - r/2 - 6, r, 4, 1, 1));
                    g2.setPaint(new GradientPaint(center - 14, center + r/2 + 2, new Color(0x424242), center + 14, center + r, new Color(0x212121)));
                    g2.fill(new RoundRectangle2D.Float(center - 14, center + r/2 + 2, 28, 8, 2, 2));
                } else { // Grand Manor Castle
                    g2.setPaint(new GradientPaint(center - r, center - r, new Color(0xCFD8DC), center + r, center + r, new Color(0x455A64)));
                    g2.fill(new RoundRectangle2D.Float(center - r - 4, center - r/4, r * 2 + 8, r * 1.1f, 4, 4));
                    g2.fill(new RoundRectangle2D.Float(center - r - 4, center - r, 8, r * 1.7f, 2, 2));
                    g2.fill(new RoundRectangle2D.Float(center + r - 4, center - r, 8, r * 1.7f, 2, 2));
                    g2.setColor(new Color(0xB71C1C));
                    Path2D.Float roof1 = new Path2D.Float();
                    roof1.moveTo(center - r - 8, center - r);
                    roof1.lineTo(center - r, center - r - 10);
                    roof1.lineTo(center - r + 8, center - r);
                    roof1.closePath();
                    g2.fill(roof1);
                    Path2D.Float roof2 = new Path2D.Float();
                    roof2.moveTo(center + r - 8, center - r);
                    roof2.lineTo(center + r, center - r - 10);
                    roof2.lineTo(center + r + 8, center - r);
                    roof2.closePath();
                    g2.fill(roof2);
                }
            }
        }
        g2.dispose();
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



    private static Color[] getFamilyColors(ItemFamily family) {
        return switch (family) {
            case WOOD        -> new Color[]{new Color(0x8B5E3C), new Color(0xD4A843), new Color(0xF5E6C8)};
            case GARDEN      -> new Color[]{new Color(0x2D7A4F), new Color(0x4CAF82), new Color(0xA8E6CF)};
            case KITCHEN     -> new Color[]{new Color(0xB5651D), new Color(0xE8A030), new Color(0xFFD4A0)};
            case WORKSHOP    -> new Color[]{new Color(0x5C5C5C), new Color(0x9A9A9A), new Color(0xE0E0E0)};
            case LIBRARY     -> new Color[]{new Color(0x4A4080), new Color(0x8080C0), new Color(0xC0C0FF)};
            case GREENHOUSE  -> new Color[]{new Color(0x2E8B57), new Color(0x66CDAA), new Color(0xB0F0D0)};
            case COURTYARD   -> new Color[]{new Color(0x708090), new Color(0xA0B0C0), new Color(0xD0E0F0)};
            case GUEST       -> new Color[]{new Color(0xB8860B), new Color(0xFFD700), new Color(0xFFFACD)};
            case TREASURE    -> new Color[]{new Color(0x8B6914), new Color(0xFFD700), new Color(0xFFEC8B)};
            case GRAND       -> new Color[]{new Color(0x8B0000), new Color(0xDC143C), new Color(0xFFB6C1)};
        };
    }

    // ─── Stage background renderer ────────────────────────────────────────────

    private static BufferedImage renderStageBackground(int stageNum, int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color[] stageCols = getStageGradient(stageNum);
        GradientPaint gp = new GradientPaint(0, 0, stageCols[0], width, height, stageCols[1]);
        g.setPaint(gp);
        g.fillRect(0, 0, width, height);

        // Subtle texture overlay
        drawSubtleTexture(g, width, height);

        // Decorative elements
        drawStageDecorations(g, stageNum, width, height);

        g.dispose();
        return img;
    }

    private static Color[] getStageGradient(int stageNum) {
        return switch (stageNum) {
            case 1  -> new Color[]{new Color(0x3D2010), new Color(0x1A0800)};  // Wood - dark brown
            case 2  -> new Color[]{new Color(0x1A3D20), new Color(0x0A1A0A)};  // Garden - dark green
            case 3  -> new Color[]{new Color(0x3D2510), new Color(0x1A0E00)};  // Kitchen - warm brown
            case 4  -> new Color[]{new Color(0x252525), new Color(0x101010)};  // Workshop - dark grey
            case 5  -> new Color[]{new Color(0x1A1840), new Color(0x080818)};  // Library - deep blue
            case 6  -> new Color[]{new Color(0x0D3020), new Color(0x041510)};  // Greenhouse - forest
            case 7  -> new Color[]{new Color(0x252830), new Color(0x101218)};  // Courtyard - slate
            case 8  -> new Color[]{new Color(0x352515), new Color(0x180E05)};  // Guest - amber
            case 9  -> new Color[]{new Color(0x352800), new Color(0x180F00)};  // Treasure - gold
            case 10 -> new Color[]{new Color(0x300808), new Color(0x150303)};  // Grand - crimson
            default -> new Color[]{new Color(0x1A1208), new Color(0x0A0804)};
        };
    }

    private static void drawSubtleTexture(Graphics2D g, int w, int h) {
        // Noise-like texture
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.03f));
        for (int i = 0; i < w * h / 200; i++) {
            int x = (int)(Math.random() * w);
            int y = (int)(Math.random() * h);
            int s = (int)(Math.random() * 3) + 1;
            g.setColor(Color.WHITE);
            g.fillRect(x, y, s, s);
        }
        g.setComposite(AlphaComposite.SrcOver);
    }

    private static void drawStageDecorations(Graphics2D g, int stageNum, int w, int h) {
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.06f));
        g.setColor(Color.WHITE);

        // Stage-specific decorative shapes in corners
        switch (stageNum) {
            case 1 -> drawWoodGrain(g, w, h);
            case 2 -> drawGardenCircles(g, w, h);
            case 5 -> drawLibraryLines(g, w, h);
            case 9 -> drawTreasureSparkles(g, w, h);
            default -> drawGenericPattern(g, w, h);
        }
        g.setComposite(AlphaComposite.SrcOver);
    }

    private static void drawWoodGrain(Graphics2D g, int w, int h) {
        g.setStroke(new BasicStroke(1.5f));
        for (int i = 0; i < h; i += 20) {
            g.drawLine(0, i, w, i + (int)(Math.random() * 10 - 5));
        }
    }

    private static void drawGardenCircles(Graphics2D g, int w, int h) {
        for (int i = 0; i < 8; i++) {
            int r = 30 + i * 20;
            g.drawOval(w / 2 - r, h / 2 - r, r * 2, r * 2);
        }
    }

    private static void drawLibraryLines(Graphics2D g, int w, int h) {
        for (int i = 0; i < h; i += 30) {
            g.drawLine(0, i, w, i);
        }
    }

    private static void drawTreasureSparkles(Graphics2D g, int w, int h) {
        for (int i = 0; i < 20; i++) {
            int x = (int)(Math.random() * w);
            int y = (int)(Math.random() * h);
            int s = (int)(Math.random() * 8) + 2;
            g.drawLine(x - s, y, x + s, y);
            g.drawLine(x, y - s, x, y + s);
        }
    }

    private static void drawGenericPattern(Graphics2D g, int w, int h) {
        for (int x = 0; x < w; x += 40) {
            for (int y = 0; y < h; y += 40) {
                g.drawRect(x, y, 20, 20);
            }
        }
    }
}
