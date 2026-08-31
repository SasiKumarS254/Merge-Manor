package com.mergemanor.ui.screens;

import com.mergemanor.model.Achievement;
import com.mergemanor.ui.MainFrame;
import com.mergemanor.ui.ScreenManager;
import com.mergemanor.ui.components.ManorButton;
import com.mergemanor.ui.components.ManorProgressBar;
import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;
import com.mergemanor.util.GameIconRenderer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Achievements screen with illustrated badges, progress rings, and locked/unlocked states.
 */
public class AchievementsScreen extends BaseScreen implements ScreenManager.Refreshable {

    private JPanel gridPanel;

    public AchievementsScreen() {
        buildUI();
    }

    @Override
    public void onShow() {
        loadAchievements();
    }

    private void buildUI() {
        setLayout(new BorderLayout());

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(20, 40, 10, 40));
        
        JLabel titleLabel = styledLabel("Achievements", AppFonts.displayMedium(), AppColors.GOLD);
        topBar.add(titleLabel, BorderLayout.WEST);

        ManorButton backBtn = new ManorButton("← Back", ManorButton.Style.SECONDARY);
        backBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.MAIN_MENU));
        topBar.add(backBtn, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        gridPanel = new JPanel(new GridLayout(0, 3, 16, 16));
        gridPanel.setOpaque(false);
        gridPanel.setBorder(new EmptyBorder(10, 40, 40, 40));

        JScrollPane scroll = new JScrollPane(gridPanel);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);
    }

    private void loadAchievements() {
        int playerId = MainFrame.getInstance().getCurrentPlayer() != null
            ? MainFrame.getInstance().getCurrentPlayer().getId() : 0;

        SwingWorker<List<Achievement>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Achievement> doInBackground() {
                return ScreenManager.getInstance().getAchievementDAO().loadAchievements(playerId);
            }

            @Override
            protected void done() {
                try {
                    renderAchievements(get());
                } catch (Exception e) {
                    /* ignore */
                }
            }
        };
        worker.execute();
    }

    private void renderAchievements(List<Achievement> achievements) {
        gridPanel.removeAll();
        for (Achievement a : achievements) {
            gridPanel.add(buildAchievementCard(a));
        }
        gridPanel.revalidate();
        gridPanel.repaint();
    }

    private JPanel buildAchievementCard(Achievement achievement) {
        boolean unlocked = achievement.isUnlocked();

        JPanel card = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Gradient card backdrop
                Color bgBase = unlocked ? AppColors.withAlpha(AppColors.GOLD, 25) : AppColors.SURFACE_CARD;
                g2.setColor(bgBase);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));

                g2.setColor(unlocked ? AppColors.GOLD_BORDER : AppColors.SEPARATOR);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(16, 16, 16, 16));

        // High fidelity vector illustration badge
        JPanel badge = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int d = Math.min(getWidth(), getHeight()) - 4;
                int x = (getWidth() - d) / 2, y = (getHeight() - d) / 2;

                // 1. Draw outer circle
                g2.setColor(unlocked ? AppColors.withAlpha(AppColors.GOLD, 40) : AppColors.SURFACE);
                g2.fillOval(x, y, d, d);
                g2.setColor(unlocked ? AppColors.GOLD_BORDER : AppColors.SEPARATOR);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(x, y, d, d);

                // 2. Draw progress outline arc
                if (!unlocked && achievement.getMaxProgress() > 1) {
                    float pct = achievement.getProgressPercent();
                    g2.setColor(AppColors.EMERALD);
                    g2.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawArc(x + 2, y + 2, d - 4, d - 4, 90, -(int)(360 * pct));
                }

                // 3. Draw vector icon
                GameIconRenderer.IconType iconType = getIconTypeForKey(achievement.getKey());
                Color iconColor = unlocked ? AppColors.GOLD : AppColors.withAlpha(AppColors.TEXT_TERTIARY, 90);
                GameIconRenderer.drawIcon(g2, iconType, x + d / 4, y + d / 4, d / 2, iconColor);

                // 4. Draw tiny lock overlay if locked
                if (!unlocked) {
                    g2.setColor(AppColors.withAlpha(Color.BLACK, 40));
                    g2.fillOval(x, y, d, d);
                    GameIconRenderer.drawIcon(g2, GameIconRenderer.IconType.LOCK, x + d * 3 / 4 - 6, y + d * 3 / 4 - 6, 14, AppColors.TEXT_TERTIARY);
                }

                g2.dispose();
            }
        };
        badge.setOpaque(false);
        badge.setPreferredSize(new Dimension(68, 68));
        badge.setMinimumSize(new Dimension(68, 68));

        JPanel topRow = new JPanel(new BorderLayout(14, 0));
        topRow.setOpaque(false);
        topRow.add(badge, BorderLayout.WEST);

        JPanel info = new JPanel(new GridBagLayout());
        info.setOpaque(false);
        GridBagConstraints igbc = new GridBagConstraints();
        igbc.gridx = 0; igbc.gridy = 0; igbc.anchor = GridBagConstraints.WEST;
        
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        titleRow.setOpaque(false);
        titleRow.add(styledLabel(achievement.getTitle(), AppFonts.bodyBold(),
            unlocked ? AppColors.GOLD : AppColors.TEXT_PRIMARY));
        titleRow.add(createDifficultyTag(achievement.getDifficulty()));
        info.add(titleRow, igbc);
        
        igbc.gridy = 1; igbc.insets = new Insets(4, 8, 0, 0);
        info.add(styledLabel(achievement.isUnlocked() ? "Unlocked!" :
            achievement.getProgress() + " / " + achievement.getMaxProgress(),
            AppFonts.caption(),
            unlocked ? AppColors.SUCCESS : AppColors.TEXT_SECONDARY), igbc);
        topRow.add(info, BorderLayout.CENTER);
        card.add(topRow, BorderLayout.NORTH);

        JLabel desc = styledLabel("<html>" + achievement.getDescription() + "</html>",
            AppFonts.caption(), AppColors.TEXT_TERTIARY);
        card.add(desc, BorderLayout.CENTER);

        if (!unlocked && achievement.getMaxProgress() > 1) {
            ManorProgressBar bar = new ManorProgressBar(AppColors.EMERALD, AppColors.SURFACE);
            bar.setProgress(achievement.getProgress(), achievement.getMaxProgress());
            card.add(bar, BorderLayout.SOUTH);
        }

        return card;
    }

    private GameIconRenderer.IconType getIconTypeForKey(String key) {
        return switch (key) {
            case Achievement.FIRST_MERGE -> GameIconRenderer.IconType.PLAY;
            case Achievement.SPEED_RUNNER -> GameIconRenderer.IconType.TIMER;
            case Achievement.MASTER_MERGER -> GameIconRenderer.IconType.MOVES;
            case Achievement.THREE_STAR_CHAMP -> GameIconRenderer.IconType.STAR;
            case Achievement.MANOR_EXPERT -> GameIconRenderer.IconType.HOME;
            case Achievement.GRAND_MASTER -> GameIconRenderer.IconType.TROPHY;
            case Achievement.PERFECT_RUN -> GameIconRenderer.IconType.ACHIEVEMENTS;
            case Achievement.COMBO_KING -> GameIconRenderer.IconType.SCORE;
            case Achievement.HINT_FREE -> GameIconRenderer.IconType.HINT;
            case Achievement.COMPLETE_ALL -> GameIconRenderer.IconType.MEDAL;
            case Achievement.COMBO_LEGEND -> GameIconRenderer.IconType.SCORE;
            case Achievement.SCORE_TYCOON -> GameIconRenderer.IconType.STAR;
            case Achievement.STAGE_CONQUEROR -> GameIconRenderer.IconType.HOME;
            case Achievement.UNDAUNTED -> GameIconRenderer.IconType.UNDO;
            default -> GameIconRenderer.IconType.MEDAL;
        };
    }

    private JLabel createDifficultyTag(String difficulty) {
        JLabel tag = new JLabel(difficulty.toUpperCase()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = switch (difficulty) {
                    case "Easy" -> new Color(46, 125, 50); // Deep green
                    case "Medium" -> new Color(245, 124, 0); // Orange
                    case "Difficult" -> new Color(198, 40, 40); // Red
                    default -> AppColors.SURFACE;
                };
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        tag.setFont(AppFonts.caption().deriveFont(Font.BOLD, 9f));
        tag.setForeground(Color.WHITE);
        tag.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        tag.setOpaque(false);
        return tag;
    }
}
