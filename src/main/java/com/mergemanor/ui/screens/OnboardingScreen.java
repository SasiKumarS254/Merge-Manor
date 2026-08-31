package com.mergemanor.ui.screens;

import com.mergemanor.assets.AssetManager;
import com.mergemanor.model.Item;
import com.mergemanor.model.ItemRegistry;
import com.mergemanor.ui.ScreenManager;
import com.mergemanor.ui.components.ManorButton;
import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;
import com.mergemanor.util.GameIconRenderer;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Short onboarding tutorial — explains the core merge mechanic.
 * 3 slides with navigation.
 */
public class OnboardingScreen extends BaseScreen {

    private int currentSlide = 0;
    private final String[][] slides = {
        { "🔀", "The Merge Rule",
          "Two identical items of the SAME type\nand SAME level merge into one better item!" },
        { "🧩", "How to Merge",
          "Click an item to select it, then click\nanother matching item to merge them together.\n\nOr drag one item onto a matching item!" },
        { "🎯", "Complete the Goal",
          "Each level has a goal — create the\nrequired items before time runs out!\n\nWatch the countdown timer — when it hits 0, the level fails." }
    };

    private JPanel emojiPanel;
    private JLabel titleLabel, descLabel;
    private ManorButton nextBtn, skipBtn;
    private JPanel dotsPanel;

    public OnboardingScreen() {
        buildUI();
    }

    private void buildUI() {
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(10, 20, 10, 20);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Title
        gbc.gridy = 0;
        JLabel welcome = styledLabel("How to Play", AppFonts.displayMedium(), AppColors.GOLD);
        welcome.setHorizontalAlignment(SwingConstants.CENTER);
        add(welcome, gbc);

        gbc.gridy = 1;
        add(vSpace(10), gbc);

        // Slide card
        gbc.gridy = 2;
        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.SURFACE_ELEVATED);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.setColor(AppColors.SEPARATOR);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 20, 20));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(500, 310));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        emojiPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int cx = w / 2;
                int cy = h / 2;

                if (currentSlide == 0) { // Slide 1: The Merge Rule (Twig + Twig -> Branch)
                    drawTutorialCard(g2, "WOOD_1", "Twig", cx - 145, cy - 45, 70, 90, false);
                    drawSymbol(g2, "+", cx - 55, cy - 10, AppColors.GOLD);
                    drawTutorialCard(g2, "WOOD_1", "Twig", cx - 25, cy - 45, 70, 90, false);
                    drawSymbol(g2, "=", cx + 55, cy - 10, AppColors.TEAL_HINT);
                    drawTutorialCard(g2, "WOOD_2", "Branch", cx + 75, cy - 45, 70, 90, true);

                } else if (currentSlide == 1) { // Slide 2: How to Merge (Branch + Branch -> Log with TAP TO MERGE)
                    drawTutorialCard(g2, "WOOD_2", "Branch", cx - 145, cy - 45, 70, 90, false);
                    drawSymbol(g2, "+", cx - 55, cy - 12, AppColors.GOLD);
                    drawSubtext(g2, "TAP TO MERGE", cx - 55, cy + 10, AppColors.GOLD);
                    drawTutorialCard(g2, "WOOD_2", "Branch", cx - 25, cy - 45, 70, 90, false);
                    drawSymbol(g2, "=", cx + 55, cy - 10, AppColors.TEAL_HINT);
                    drawTutorialCard(g2, "WOOD_3", "Log", cx + 75, cy - 45, 70, 90, true);

                } else { // Slide 3: Complete the Goal (Log Goal + Timer budget bar)
                    drawTutorialCard(g2, "WOOD_3", "Log", cx - 125, cy - 45, 70, 90, false);
                    // Draw goal checkmark badge
                    g2.setColor(AppColors.SUCCESS);
                    g2.fillOval(cx - 125 + 54, cy - 45 - 6, 22, 22);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.drawLine(cx - 125 + 60, cy - 35, cx - 125 + 64, cy - 31);
                    g2.drawLine(cx - 125 + 64, cy - 31, cx - 125 + 70, cy - 39);

                    // Timer Display Pill
                    int pillX = cx + 25;
                    int pillY = cy - 38;
                    int pillW = 96;
                    int pillH = 26;
                    g2.setColor(AppColors.withAlpha(Color.BLACK, 150));
                    g2.fillRoundRect(pillX, pillY, pillW, pillH, pillH, pillH);
                    g2.setColor(AppColors.TEAL_HINT);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(pillX, pillY, pillW - 1, pillH - 1, pillH, pillH);
                    
                    g2.setFont(AppFonts.bodyBold().deriveFont(12f));
                    String timerText = "4:25";
                    FontMetrics pfm = g2.getFontMetrics();
                    int textW = pfm.stringWidth(timerText);
                    int iconSz = 12;
                    int gap = 4;
                    int totalW = iconSz + gap + textW;
                    int startX = pillX + (pillW - totalW) / 2;
                    GameIconRenderer.drawIcon(g2, GameIconRenderer.IconType.TIMER, startX, pillY + (pillH - iconSz) / 2, iconSz, AppColors.TEAL_HINT);
                    g2.drawString(timerText, startX + iconSz + gap, pillY + 17);

                    // Time Budget progress bar
                    int barX = cx + 15;
                    int barY = cy + 12;
                    int barW = 116;
                    g2.setFont(AppFonts.caption().deriveFont(Font.BOLD, 9f));
                    g2.setColor(AppColors.GOLD);
                    g2.drawString("TIME BUDGET", barX, barY);
                    
                    g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 200));
                    g2.fillRoundRect(barX, barY + 6, barW, 6, 4, 4);
                    g2.setColor(AppColors.SUCCESS);
                    g2.fillRoundRect(barX, barY + 6, (int)(barW * 0.75f), 6, 4, 4);

                    g2.setFont(AppFonts.caption().deriveFont(8f));
                    g2.setColor(AppColors.TEXT_TERTIARY);
                    g2.drawString("0:00", barX, barY + 22);
                    g2.drawString("4:30", barX + barW - g2.getFontMetrics().stringWidth("4:30"), barY + 22);
                }
                g2.dispose();
            }

            private void drawTutorialCard(Graphics2D g2, String itemId, String itemName, int x, int y, int w, int h, boolean glowing) {
                Item item = ItemRegistry.getInstance().getById(itemId);
                if (item == null) return;

                // Drop shadow
                g2.setColor(new Color(0, 0, 0, 70));
                g2.fillRoundRect(x + 2, y + 3, w, h, 14, 14);

                // Card bg
                g2.setColor(AppColors.SURFACE_CARD);
                g2.fillRoundRect(x, y, w, h, 14, 14);

                // Card border
                if (glowing) {
                    // Glow ring
                    g2.setColor(AppColors.withAlpha(AppColors.GOLD_GLOW, 90));
                    g2.setStroke(new BasicStroke(3.5f));
                    g2.drawRoundRect(x - 2, y - 2, w + 4, h + 4, 16, 16);

                    g2.setColor(AppColors.CELL_SELECTED);
                    g2.setStroke(new BasicStroke(1.5f));
                } else {
                    g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 90));
                    g2.setStroke(new BasicStroke(1.2f));
                }
                g2.drawRoundRect(x, y, w, h, 14, 14);

                // Draw item icon
                int iconSz = 48;
                java.awt.image.BufferedImage icon = AssetManager.getItemIcon(item, iconSz);
                if (icon != null) {
                    g2.drawImage(icon, x + (w - iconSz) / 2, y + 10, null);
                }

                // Draw item name
                g2.setFont(AppFonts.caption().deriveFont(Font.BOLD, 10f));
                g2.setColor(glowing ? AppColors.GOLD_LIGHT : AppColors.TEXT_SECONDARY);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(itemName, x + (w - fm.stringWidth(itemName)) / 2, y + h - 12);
            }

            private void drawSymbol(Graphics2D g2, String symbol, int cx, int cy, Color color) {
                g2.setFont(AppFonts.displayMedium().deriveFont(Font.BOLD, 22f));
                g2.setColor(color);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(symbol, cx - fm.stringWidth(symbol) / 2, cy + fm.getAscent() / 2 - 2);
            }

            private void drawSubtext(Graphics2D g2, String text, int cx, int cy, Color color) {
                g2.setFont(AppFonts.caption().deriveFont(Font.BOLD, 7f));
                g2.setColor(color);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(text, cx - fm.stringWidth(text) / 2, cy + fm.getAscent() / 2);
            }
        };
        emojiPanel.setOpaque(false);
        emojiPanel.setPreferredSize(new Dimension(480, 150));
        emojiPanel.setMinimumSize(new Dimension(480, 150));
        emojiPanel.setMaximumSize(new Dimension(480, 150));
        emojiPanel.setAlignmentX(CENTER_ALIGNMENT);

        titleLabel = new JLabel("", SwingConstants.CENTER);
        titleLabel.setFont(AppFonts.displaySmall());
        titleLabel.setForeground(AppColors.GOLD);
        titleLabel.setAlignmentX(CENTER_ALIGNMENT);

        descLabel = new JLabel("", SwingConstants.CENTER);
        descLabel.setFont(AppFonts.body());
        descLabel.setForeground(AppColors.TEXT_PRIMARY);
        descLabel.setVerticalAlignment(SwingConstants.TOP);
        descLabel.setAlignmentX(CENTER_ALIGNMENT);
        descLabel.setHorizontalAlignment(SwingConstants.CENTER);

        content.add(emojiPanel);
        content.add(Box.createRigidArea(new Dimension(0, 10)));
        content.add(titleLabel);
        content.add(Box.createRigidArea(new Dimension(0, 10)));
        content.add(descLabel);
        card.add(content, BorderLayout.CENTER);
        add(card, gbc);

        // Dots
        gbc.gridy = 3;
        dotsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        dotsPanel.setOpaque(false);
        add(dotsPanel, gbc);

        // Buttons
        gbc.gridy = 4;
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btnRow.setOpaque(false);
        skipBtn = new ManorButton("Skip", ManorButton.Style.SECONDARY);
        skipBtn.addActionListener(e -> finishOnboarding());
        nextBtn = new ManorButton("Next >", ManorButton.Style.PRIMARY);
        nextBtn.addActionListener(e -> advanceSlide());
        btnRow.add(skipBtn);
        btnRow.add(nextBtn);
        add(btnRow, gbc);

        updateSlide();
    }

    private void updateSlide() {
        emojiPanel.repaint();
        titleLabel.setText(slides[currentSlide][1]);
        // Convert \n to HTML
        String html = "<html><center>" + slides[currentSlide][2].replace("\n", "<br>") + "</center></html>";
        descLabel.setText(html);

        dotsPanel.removeAll();
        for (int i = 0; i < slides.length; i++) {
            JLabel dot = new JLabel("●");
            dot.setFont(new Font(Font.DIALOG, Font.PLAIN, i == currentSlide ? 14 : 10));
            dot.setForeground(i == currentSlide ? AppColors.GOLD : AppColors.TEXT_TERTIARY);
            dotsPanel.add(dot);
        }
        dotsPanel.revalidate();
        dotsPanel.repaint();

        nextBtn.setText(currentSlide == slides.length - 1 ? "Start Playing!" : "Next >");
        skipBtn.setVisible(currentSlide < slides.length - 1);
    }

    private void advanceSlide() {
        if (currentSlide < slides.length - 1) {
            currentSlide++;
            updateSlide();
        } else {
            finishOnboarding();
        }
    }

    private void finishOnboarding() {
        ScreenManager.getInstance().navigate(ScreenManager.Screen.MAIN_MENU);
    }
}
