package com.mergemanor.ui.screens;

import com.mergemanor.model.Player;
import com.mergemanor.ui.MainFrame;
import com.mergemanor.ui.ScreenManager;
import com.mergemanor.ui.components.ManorButton;
import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Grand Finale screen shown after completing all 50 levels.
 * "GRAND MANOR MASTER" experience with full stats.
 */
public class GrandFinaleScreen extends BaseScreen implements ScreenManager.Refreshable {

    public GrandFinaleScreen() {
        buildUI();
    }

    @Override
    public void onShow() {
        refreshContent();
    }

    private void buildUI() {
        setLayout(new GridBagLayout());
        buildContent();
    }

    private void buildContent() {
        removeAll();
        Player player = MainFrame.getInstance().getCurrentPlayer();
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.insets = new Insets(8, 20, 8, 20);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Grand title
        gbc.gridy = 0;
        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                com.mergemanor.util.GameIconRenderer.drawIcon(g2, com.mergemanor.util.GameIconRenderer.IconType.HOME, (getWidth() - 72) / 2, 0, 72, AppColors.GOLD);
                g2.dispose();
            }
        };
        iconPanel.setPreferredSize(new Dimension(72, 72));
        iconPanel.setOpaque(false);
        add(iconPanel, gbc);

        gbc.gridy = 1;
        JLabel title = styledLabel("GRAND MANOR MASTER!", AppFonts.displayLarge(), AppColors.GOLD);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        add(title, gbc);

        gbc.gridy = 2;
        JLabel subtitle = styledLabel("You have conquered all 50 levels and restored the manor to its former glory!",
            AppFonts.displaySmall(), AppColors.TEXT_SECONDARY);
        subtitle.setHorizontalAlignment(SwingConstants.CENTER);
        add(subtitle, gbc);

        gbc.gridy = 3;
        add(vSpace(20), gbc);

        // Stats card
        gbc.gridy = 4;
        JPanel statsCard = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.SURFACE_ELEVATED);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                GradientPaint gp = new GradientPaint(0, 0, AppColors.withAlpha(AppColors.GOLD, 30),
                    0, getHeight(), AppColors.withAlpha(AppColors.GOLD, 5));
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.setColor(AppColors.GOLD);
                g2.setStroke(new java.awt.BasicStroke(2f));
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 20, 20));
                g2.dispose();
            }
        };
        statsCard.setOpaque(false);
        statsCard.setLayout(new GridLayout(2, 3, 20, 12));
        statsCard.setBorder(new EmptyBorder(24, 30, 24, 30));
        statsCard.setPreferredSize(new Dimension(600, 160));

        if (player != null) {
            addStatItem(statsCard, com.mergemanor.util.GameIconRenderer.IconType.STAR, "Total Stars", String.valueOf(player.getTotalStars()));
            addStatItem(statsCard, com.mergemanor.util.GameIconRenderer.IconType.SCORE, "Total Score", String.valueOf(player.getTotalScore()));
            addStatItem(statsCard, com.mergemanor.util.GameIconRenderer.IconType.MOVES, "Total Merges", String.valueOf(player.getTotalMerges()));
            addStatItem(statsCard, com.mergemanor.util.GameIconRenderer.IconType.PLAY, "Levels Done", "50 / 50");
            addStatItem(statsCard, com.mergemanor.util.GameIconRenderer.IconType.TROPHY, "Stages", "10 / 10");
            addStatItem(statsCard, com.mergemanor.util.GameIconRenderer.IconType.MEDAL, "Achievements", player.getAchievementCount() + " / 10");
        }
        add(statsCard, gbc);

        gbc.gridy = 5;
        add(vSpace(20), gbc);

        // Buttons
        gbc.gridy = 6;
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btnRow.setOpaque(false);

        ManorButton menuBtn = new ManorButton("🏠  Main Menu", ManorButton.Style.PRIMARY);
        menuBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.MAIN_MENU));
        btnRow.add(menuBtn);

        ManorButton lbBtn = new ManorButton("🏆  Leaderboard", ManorButton.Style.SECONDARY);
        lbBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.LEADERBOARD));
        btnRow.add(lbBtn);

        ManorButton profileBtn = new ManorButton("👤  My Profile", ManorButton.Style.SECONDARY);
        profileBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.PROFILE));
        btnRow.add(profileBtn);

        add(btnRow, gbc);
        revalidate();
        repaint();
    }

    private void addStatItem(JPanel panel, com.mergemanor.util.GameIconRenderer.IconType iconType, String title, String value) {
        JPanel item = new JPanel();
        item.setOpaque(false);
        item.setLayout(new BoxLayout(item, BoxLayout.Y_AXIS));

        JPanel iconRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        iconRow.setOpaque(false);
        iconRow.setAlignmentX(LEFT_ALIGNMENT);

        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                com.mergemanor.util.GameIconRenderer.drawIcon(g2, iconType, 0, 0, 18, AppColors.GOLD);
                g2.dispose();
            }
        };
        iconPanel.setPreferredSize(new Dimension(18, 18));
        iconPanel.setOpaque(false);

        JLabel valOnly = new JLabel(value);
        valOnly.setFont(AppFonts.bodyBold().deriveFont(18f));
        valOnly.setForeground(AppColors.GOLD);

        iconRow.add(iconPanel);
        iconRow.add(valOnly);
        item.add(iconRow);

        JLabel titleLabel = styledLabel(title, AppFonts.caption(), AppColors.TEXT_TERTIARY);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        item.add(titleLabel);

        panel.add(item);
    }

    private void refreshContent() {
        buildContent();
    }
}
