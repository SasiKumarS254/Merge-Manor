package com.mergemanor.ui.components;

import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;
import com.mergemanor.util.GameIconRenderer;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * A fully custom-painted button for Merge Manor.
 * Supports PRIMARY, SECONDARY, DANGER, GHOST, and ICON styles.
 * Renders high-fidelity custom vector icons based on label symbols to ensure correct rendering.
 */
public class ManorButton extends JButton {

    public enum Style { PRIMARY, SECONDARY, DANGER, GHOST, ICON, OUTLINED }

    private Style style;
    private boolean hovered = false;
    private boolean pressed = false;

    // Vector Icon properties
    private GameIconRenderer.IconType iconType = GameIconRenderer.IconType.NONE;
    private String strippedText = "";
    private boolean isIconAtEnd = false;

    private static final int ARC = 14;

    public ManorButton(String text) {
        this(text, Style.PRIMARY);
    }

    public ManorButton(String text, Style style) {
        super(text);
        this.style = style;
        configure();
    }

    public ManorButton(String emoji, String tooltip, Style style) {
        super("");
        setToolTipText(tooltip);
        this.style = style;
        if (style == Style.ICON) {
            mapEmojiToIconType(emoji);
        }
        configure();
    }

    private void configure() {
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(AppFonts.button());
        setForeground(getTextColor());

        parseIconFromText();

        Dimension prefSize = getPreferredSize();
        if (style == Style.ICON) {
            setPreferredSize(new Dimension(44, 44));
        } else {
            setPreferredSize(new Dimension(Math.max(prefSize.width + 36, 130), 44));
        }

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true;  repaint(); }
            @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
            @Override public void mousePressed(MouseEvent e) {
                if (isEnabled()) {
                    com.mergemanor.util.SoundManager.getInstance().playClick();
                }
                pressed = true;
                repaint();
            }
            @Override public void mouseReleased(MouseEvent e){ pressed = false; repaint(); }
        });
    }

    private void mapEmojiToIconType(String emoji) {
        if (emoji == null || emoji.isEmpty()) return;
        if (emoji.contains("⏸")) this.iconType = GameIconRenderer.IconType.PAUSE;
        else if (emoji.contains("⚙")) this.iconType = GameIconRenderer.IconType.SETTINGS;
        else if (emoji.contains("▶")) this.iconType = GameIconRenderer.IconType.PLAY;
        else if (emoji.contains("💡")) this.iconType = GameIconRenderer.IconType.HINT;
        else if (emoji.contains("↩") || emoji.contains("↺")) this.iconType = GameIconRenderer.IconType.UNDO;
        else if (emoji.contains("🏠")) this.iconType = GameIconRenderer.IconType.HOME;
        else if (emoji.contains("✕")) this.iconType = GameIconRenderer.IconType.EXIT;
        else if (emoji.contains("🏆")) this.iconType = GameIconRenderer.IconType.TROPHY;
        else if (emoji.contains("🏅") || emoji.contains("🎖")) this.iconType = GameIconRenderer.IconType.MEDAL;
        else if (emoji.contains("✦")) this.iconType = GameIconRenderer.IconType.ADD;
    }

    private void parseIconFromText() {
        String originalText = getText();
        if (originalText == null || originalText.isEmpty()) {
            this.strippedText = "";
            return;
        }

        String prefix = "";
        if (originalText.startsWith("←")) { this.iconType = GameIconRenderer.IconType.BACK; prefix = "←"; }
        else if (originalText.startsWith("▶")) { this.iconType = GameIconRenderer.IconType.PLAY; prefix = "▶"; }
        else if (originalText.startsWith("✕")) { this.iconType = GameIconRenderer.IconType.EXIT; prefix = "✕"; }
        else if (originalText.startsWith("🏠")) { this.iconType = GameIconRenderer.IconType.HOME; prefix = "🏠"; }
        else if (originalText.startsWith("🏆")) { this.iconType = GameIconRenderer.IconType.TROPHY; prefix = "🏆"; }
        else if (originalText.startsWith("👤")) { this.iconType = GameIconRenderer.IconType.PROFILE; prefix = "👤"; }
        else if (originalText.startsWith("🏅")) { this.iconType = GameIconRenderer.IconType.MEDAL; prefix = "🏅"; }
        else if (originalText.startsWith("🎖️")) { this.iconType = GameIconRenderer.IconType.MEDAL; prefix = "🎖️"; }
        else if (originalText.startsWith("🎖")) { this.iconType = GameIconRenderer.IconType.MEDAL; prefix = "🎖"; }
        else if (originalText.startsWith("📊")) { this.iconType = GameIconRenderer.IconType.STATISTICS; prefix = "📊"; }
        else if (originalText.startsWith("⚙️")) { this.iconType = GameIconRenderer.IconType.SETTINGS; prefix = "⚙️"; }
        else if (originalText.startsWith("⚙")) { this.iconType = GameIconRenderer.IconType.SETTINGS; prefix = "⚙"; }
        else if (originalText.startsWith("⏸")) { this.iconType = GameIconRenderer.IconType.PAUSE; prefix = "⏸"; }
        else if (originalText.startsWith("↩")) { this.iconType = GameIconRenderer.IconType.UNDO; prefix = "↩"; }
        else if (originalText.startsWith("💡")) { this.iconType = GameIconRenderer.IconType.HINT; prefix = "💡"; }
        else if (originalText.startsWith("↺")) { this.iconType = GameIconRenderer.IconType.UNDO; prefix = "↺"; }
        else if (originalText.startsWith("💾")) { this.iconType = GameIconRenderer.IconType.SCORE; prefix = "💾"; }
        else if (originalText.startsWith("📋")) { this.iconType = GameIconRenderer.IconType.STATISTICS; prefix = "📋"; }
        else if (originalText.startsWith("🗑")) { this.iconType = GameIconRenderer.IconType.EXIT; prefix = "🗑"; }
        else if (originalText.startsWith("✦")) { this.iconType = GameIconRenderer.IconType.ADD; prefix = "✦"; }

        if (!prefix.isEmpty()) {
            this.strippedText = originalText.substring(prefix.length()).trim();
        } else if (originalText.endsWith("→")) {
            this.iconType = GameIconRenderer.IconType.PLAY;
            this.strippedText = originalText.substring(0, originalText.length() - 1).trim();
            this.isIconAtEnd = true;
        } else {
            this.iconType = GameIconRenderer.IconType.NONE;
            this.strippedText = originalText;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // 1. Paint Background with gradient & bevel states
        if (isEnabled()) {
            paintBackground(g2, w, h);
        } else {
            g2.setColor(AppColors.BTN_DISABLED);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, ARC, ARC));
            g2.setColor(AppColors.SEPARATOR);
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, ARC, ARC));
        }

        // 2. Paint Vector Icon & Text centered
        Color textColor = isEnabled() ? getTextColor() : AppColors.TEXT_TERTIARY;
        g2.setColor(textColor);
        g2.setFont(getFont());

        if (style == Style.ICON) {
            int iconSize = 22;
            GameIconRenderer.drawIcon(g2, iconType, (w - iconSize) / 2, (h - iconSize) / 2, iconSize, textColor);
        } else {
            FontMetrics fm = g2.getFontMetrics();
            int textW = fm.stringWidth(strippedText);
            int textH = fm.getAscent() - fm.getDescent();
            int textY = (h + textH) / 2;

            if (iconType != GameIconRenderer.IconType.NONE) {
                int iconSize = 16;
                int gap = 8;
                int totalW = iconSize + gap + textW;
                int startX = (w - totalW) / 2;

                if (isIconAtEnd) {
                    g2.drawString(strippedText, startX, textY);
                    GameIconRenderer.drawIcon(g2, iconType, startX + textW + gap, (h - iconSize) / 2, iconSize, textColor);
                } else {
                    GameIconRenderer.drawIcon(g2, iconType, startX, (h - iconSize) / 2, iconSize, textColor);
                    g2.drawString(strippedText, startX + iconSize + gap, textY);
                }
            } else {
                int tx = (w - textW) / 2;
                g2.drawString(strippedText, tx, textY);
            }
        }

        g2.dispose();
    }

    private void paintBackground(Graphics2D g2, int w, int h) {
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(0, 0, w, h, ARC, ARC);

        switch (style) {
            case PRIMARY -> {
                Color base = pressed ? AppColors.GOLD_DARK
                           : hovered ? AppColors.BTN_PRIMARY_HOVER
                           : AppColors.BTN_PRIMARY;
                // Main gradient fill
                GradientPaint gp = new GradientPaint(0, 0, AppColors.lighten(base, 0.25f),
                                                     0, h, AppColors.darken(base, 0.2f));
                g2.setPaint(gp);
                g2.fill(shape);
                // Inner top shimmer
                if (!pressed) {
                    GradientPaint shimmer = new GradientPaint(0, 0,
                        AppColors.withAlpha(new Color(255, 255, 255), 55),
                        0, h / 2,
                        AppColors.withAlpha(new Color(255, 255, 255), 0));
                    g2.setPaint(shimmer);
                    g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h / 2f, ARC, ARC));
                }
                // Gold border
                g2.setColor(AppColors.GOLD_DARK);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(shape);
            }
            case SECONDARY -> {
                Color base = pressed ? AppColors.darken(AppColors.SURFACE_CARD, 0.2f)
                           : hovered ? AppColors.BTN_SECONDARY_HOVER
                           : AppColors.BTN_SECONDARY;
                GradientPaint gp = new GradientPaint(0, 0, AppColors.lighten(base, 0.12f),
                                                     0, h, AppColors.darken(base, 0.12f));
                g2.setPaint(gp);
                g2.fill(shape);
                g2.setColor(AppColors.SEPARATOR);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(shape);
            }
            case OUTLINED -> {
                // Transparent background with gold rounded border (Figma Leaderboard/Achievements style)
                if (hovered || pressed) {
                    g2.setColor(AppColors.withAlpha(AppColors.GOLD, pressed ? 50 : 28));
                    g2.fill(shape);
                }
                g2.setColor(hovered ? AppColors.GOLD_LIGHT : AppColors.BTN_OUTLINED);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(shape);
            }
            case DANGER -> {
                Color base = pressed ? AppColors.darken(AppColors.BTN_DANGER, 0.2f)
                           : hovered ? AppColors.BTN_DANGER_HOVER
                           : AppColors.BTN_DANGER;
                GradientPaint gp = new GradientPaint(0, 0, AppColors.lighten(base, 0.15f),
                                                     0, h, AppColors.darken(base, 0.2f));
                g2.setPaint(gp);
                g2.fill(shape);
                g2.setColor(AppColors.darken(base, 0.3f));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(shape);
            }
            case GHOST -> {
                if (hovered) {
                    g2.setColor(AppColors.withAlpha(AppColors.GOLD, pressed ? 45 : 25));
                    g2.fill(shape);
                }
                g2.setColor(hovered ? AppColors.GOLD : AppColors.TEXT_SECONDARY);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(shape);
            }
            case ICON -> {
                if (hovered || pressed) {
                    g2.setColor(AppColors.withAlpha(AppColors.GOLD, pressed ? 60 : 35));
                    g2.fill(shape);
                    g2.setColor(AppColors.GOLD);
                    g2.draw(shape);
                }
            }
        }
    }

    private Color getTextColor() {
        return switch (style) {
            case PRIMARY -> AppColors.BTN_PRIMARY_TEXT;
            case SECONDARY -> AppColors.TEXT_PRIMARY;
            case OUTLINED -> hovered ? AppColors.GOLD_LIGHT : AppColors.TEXT_SECONDARY;
            case DANGER -> AppColors.TEXT_PRIMARY;
            case GHOST -> hovered ? AppColors.GOLD : AppColors.TEXT_SECONDARY;
            case ICON -> AppColors.TEXT_PRIMARY;
        };
    }

    @Override
    public void setText(String text) {
        super.setText(text);
        parseIconFromText();
        repaint();
    }
}
