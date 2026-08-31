package com.mergemanor.ui.screens;

import com.mergemanor.model.Player;
import com.mergemanor.ui.MainFrame;
import com.mergemanor.ui.ScreenManager;
import com.mergemanor.ui.components.ManorButton;
import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;
import com.mergemanor.util.GameIconRenderer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Statistics screen with gameplay overview.
 */
public class StatisticsScreen extends BaseScreen implements ScreenManager.Refreshable {

    private JPanel contentPanel;

    public StatisticsScreen() {
        buildUI();
    }

    @Override
    public void onShow() {
        refreshStats();
    }

    private void buildUI() {
        setLayout(new BorderLayout());

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(20, 40, 10, 40));
        
        JLabel titleLabel = styledLabel("Statistics", AppFonts.displayMedium(), AppColors.GOLD);
        topBar.add(titleLabel, BorderLayout.WEST);

        ManorButton backBtn = new ManorButton("← Back", ManorButton.Style.SECONDARY);
        backBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.MAIN_MENU));
        topBar.add(backBtn, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        contentPanel = new JPanel(new GridLayout(0, 3, 16, 16));
        contentPanel.setOpaque(false);
        contentPanel.setBorder(new EmptyBorder(10, 40, 40, 40));
        add(contentPanel, BorderLayout.CENTER);
    }

    private void refreshStats() {
        contentPanel.removeAll();
        Player p = MainFrame.getInstance().getCurrentPlayer();
        if (p == null) {
            contentPanel.revalidate();
            return;
        }

        // Struct: IconType, Title, Value, Subtitle
        Object[][] stats = {
            { GameIconRenderer.IconType.STAR,         "Total Stars",       String.valueOf(p.getTotalStars()),       "out of 150 possible stars" },
            { GameIconRenderer.IconType.SCORE,        "Total Score",       String.valueOf(p.getTotalScore()),       "points accumulated" },
            { GameIconRenderer.IconType.MOVES,        "Total Merges",      String.valueOf(p.getTotalMerges()),      "successful merges performed" },
            { GameIconRenderer.IconType.ACHIEVEMENTS, "Levels Completed",  p.getLevelsCompleted() + " / 50",       "completed milestones" },
            { GameIconRenderer.IconType.HOME,         "Current Stage",     "Stage " + p.getCurrentStage(),        "manor room unlocked" },
            { GameIconRenderer.IconType.TROPHY,       "Current Level",     "Level " + p.getCurrentLevel(),        "active node" },
        };

        for (Object[] stat : stats) {
            GameIconRenderer.IconType iconType = (GameIconRenderer.IconType) stat[0];
            String title = (String) stat[1];
            String value = (String) stat[2];
            String subtitle = (String) stat[3];
            contentPanel.add(buildStatCard(iconType, title, value, subtitle));
        }

        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private JPanel buildStatCard(GameIconRenderer.IconType iconType, String title, String value, String subtitle) {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.SURFACE_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                
                g2.setColor(AppColors.SEPARATOR);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 16, 16, 16));
        card.setPreferredSize(new Dimension(220, 150));

        // Custom Vector Icon
        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                GameIconRenderer.drawIcon((Graphics2D) g, iconType, 0, 0, getWidth(), AppColors.GOLD);
            }
        };
        iconPanel.setPreferredSize(new Dimension(32, 32));
        iconPanel.setMinimumSize(new Dimension(32, 32));
        iconPanel.setMaximumSize(new Dimension(32, 32));
        iconPanel.setOpaque(false);
        iconPanel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(iconPanel);
        card.add(Box.createRigidArea(new Dimension(0, 8)));

        JLabel valueLabel = styledLabel(value, AppFonts.scoreLarge(), AppColors.GOLD);
        valueLabel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(valueLabel);
        card.add(Box.createRigidArea(new Dimension(0, 2)));

        JLabel titleLabel = styledLabel(title, AppFonts.bodyBold(), AppColors.TEXT_PRIMARY);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        card.add(titleLabel);

        if (!subtitle.isEmpty()) {
            JLabel subLabel = styledLabel(subtitle, AppFonts.caption(), AppColors.TEXT_TERTIARY);
            subLabel.setAlignmentX(LEFT_ALIGNMENT);
            card.add(subLabel);
        }

        return card;
    }
}
