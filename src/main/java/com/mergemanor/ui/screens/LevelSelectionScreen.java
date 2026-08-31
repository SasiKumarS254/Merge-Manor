package com.mergemanor.ui.screens;

import com.mergemanor.assets.AssetManager;
import com.mergemanor.engine.LevelConfigurator;
import com.mergemanor.model.LevelConfig;
import com.mergemanor.model.StageConfig;
import com.mergemanor.ui.ScreenManager;
import com.mergemanor.ui.components.ManorButton;
import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;
import com.mergemanor.util.GameIconRenderer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Level selection screen — 5 level cards for the selected stage.
 */
public class LevelSelectionScreen extends BaseScreen implements ScreenManager.Refreshable {

    private JPanel gridPanel;
    private JLabel stageTitle;

    public LevelSelectionScreen() {
        buildUI();
    }

    @Override
    public void onShow() {
        refreshCards();
    }

    private void buildUI() {
        setLayout(new BorderLayout());

        // Top bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(20, 40, 10, 40));

        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        titlePanel.setOpaque(false);

        ManorButton backBtn = new ManorButton("← Stages", ManorButton.Style.SECONDARY);
        backBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.STAGE_SELECT));
        titlePanel.add(backBtn);

        stageTitle = styledLabel("", AppFonts.displayMedium(), AppColors.GOLD);
        titlePanel.add(stageTitle);
        topBar.add(titlePanel, BorderLayout.WEST);
        add(topBar, BorderLayout.NORTH);

        // Grid
        gridPanel = new JPanel(new GridLayout(1, 5, 20, 0));
        gridPanel.setOpaque(false);
        gridPanel.setBorder(new EmptyBorder(30, 60, 60, 60));
        add(gridPanel, BorderLayout.CENTER);
    }

    private void refreshCards() {
        if (gridPanel == null) return;
        ScreenManager sm = ScreenManager.getInstance();
        int stageNum = sm.getSelectedStage();

        LevelConfigurator conf = sm.getConfigurator();
        StageConfig stage = conf.getStage(stageNum);
        if (stage == null) return;

        stageTitle.setText("Stage " + stageNum + " — " + stage.getStageName());
        stageTheme = stageNum;

        gridPanel.removeAll();
        Color themeColor = new Color(stage.getThemeColor()[0], stage.getThemeColor()[1], stage.getThemeColor()[2]);

        for (int l = 1; l <= 5; l++) {
            LevelConfig level = stage.getLevel(l);
            boolean unlocked = sm.isLevelUnlocked(stageNum, l);
            int stars = sm.getStars(stageNum, l);
            int[] stats = sm.getProgressDAO().getLevelStats(
                sm.getFrame().getCurrentPlayer() != null ? sm.getFrame().getCurrentPlayer().getId() : 0,
                stageNum, l);

            gridPanel.add(createLevelCard(level, unlocked, stars, stats, themeColor, sm));
        }

        gridPanel.revalidate();
        gridPanel.repaint();
    }

    private JPanel createLevelCard(LevelConfig config, boolean unlocked, int stars,
                                   int[] stats, Color themeColor, ScreenManager sm) {
        int stageNum = config.getStageNum();
        int levelNum = config.getLevelNum();
        boolean completed = stars > 0;

        JPanel card = new JPanel(new BorderLayout(0, 8)) {
            boolean hovered = false;

            {
                if (unlocked) {
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    addMouseListener(new MouseAdapter() {
                        @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                        @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
                        @Override public void mouseClicked(MouseEvent e) {
                            sm.navigateToGameplay(stageNum, levelNum);
                        }
                    });
                }
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                // 1. Soft 3D drop shadow
                g2.setColor(new Color(0, 0, 0, 95));
                g2.fillRoundRect(3, 5, w - 6, h - 8, 18, 18);

                // 2. Glossy 3D card background gradient
                Color topC, botC;
                if (!unlocked) {
                    topC = new Color(0x271913);
                    botC = new Color(0x130A05);
                } else if (completed) {
                    topC = hovered ? AppColors.lighten(AppColors.SUCCESS_BG, 0.08f) : AppColors.SUCCESS_BG;
                    botC = AppColors.darken(AppColors.SUCCESS_BG, 0.25f);
                } else {
                    topC = hovered ? AppColors.lighten(AppColors.SURFACE_CARD, 0.08f) : AppColors.SURFACE_CARD;
                    botC = AppColors.darken(AppColors.SURFACE_CARD, 0.35f);
                }

                GradientPaint gp = new GradientPaint(0, 0, topC, 0, h, botC);
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, w, h, 18, 18);

                // 3. Bevel Highlights (top/left) and Shadows (bottom/right)
                g2.setStroke(new BasicStroke(1f));
                g2.setColor(new Color(255, 255, 255, unlocked ? 40 : 15));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 17, 17); // top light bevel

                // 4. Gold / Success highlight border
                if (unlocked) {
                    Color borderC = completed ? AppColors.SUCCESS : themeColor;
                    g2.setColor(hovered ? AppColors.lighten(borderC, 0.2f) : AppColors.withAlpha(borderC, 120));
                    g2.setStroke(new BasicStroke(hovered ? 2.2f : 1.2f));
                    g2.drawRoundRect(0, 0, w - 1, h - 1, 18, 18);

                    // Glowing top cap
                    g2.setColor(completed ? AppColors.SUCCESS : AppColors.withAlpha(themeColor, 180));
                    g2.fillRoundRect(0, 0, w, 8, 18, 18);
                    g2.fillRect(0, 4, w, 4);
                } else {
                    g2.setColor(AppColors.withAlpha(Color.BLACK, 130));
                    g2.fillRoundRect(0, 0, w, h, 18, 18);
                    g2.setColor(AppColors.SEPARATOR);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(0, 0, w - 1, h - 1, 18, 18);
                }

                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(16, 12, 14, 12));

        // Level title + lock
        if (unlocked) {
            JLabel numLabel = styledLabel(String.valueOf(levelNum), AppFonts.scoreLarge(), completed ? AppColors.SUCCESS : AppColors.TEXT_PRIMARY);
            numLabel.setHorizontalAlignment(SwingConstants.CENTER);
            card.add(numLabel, BorderLayout.NORTH);
        } else {
            JPanel lockIconPanel = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    GameIconRenderer.drawIcon((Graphics2D) g, GameIconRenderer.IconType.LOCK, (getWidth() - 32) / 2, 0, 32, AppColors.TEXT_TERTIARY);
                }
            };
            lockIconPanel.setOpaque(false);
            lockIconPanel.setPreferredSize(new Dimension(32, 32));
            card.add(lockIconPanel, BorderLayout.NORTH);
        }

        // Center: goal info
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        if (unlocked) {
            // Goal target icon and name
            if (config.getGoal().getPrimaryTarget() != null) {
                final com.mergemanor.model.Item targetItem = config.getGoal().getPrimaryTarget();
                JPanel targetIconPanel = new JPanel() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        super.paintComponent(g);
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                        int w = getWidth();
                        int h = getHeight();

                        // Draw 3D gold pedestal base
                        g2.setColor(new Color(0, 0, 0, 75)); // base shadow
                        g2.fillOval(4, h - 14, w - 8, 10);
                        
                        GradientPaint gp = new GradientPaint(
                            0, h - 13, AppColors.withAlpha(AppColors.GOLD, 160),
                            0, h - 5, AppColors.withAlpha(AppColors.GOLD, 10));
                        g2.setPaint(gp);
                        g2.fillOval(5, h - 13, w - 10, 8);

                        // Draw actual item icon slightly hovering
                        java.awt.image.BufferedImage img = AssetManager.getItemIcon(targetItem, w - 10);
                        if (img != null) {
                            g2.drawImage(img, 5, 0, null);
                        }
                        g2.dispose();
                    }
                };
                targetIconPanel.setOpaque(false);
                targetIconPanel.setPreferredSize(new Dimension(56, 56));
                targetIconPanel.setAlignmentX(CENTER_ALIGNMENT);
                center.add(targetIconPanel);

                JLabel goalLabel = styledLabel(targetItem.getName(), AppFonts.bodySmall(), AppColors.TEXT_SECONDARY);
                goalLabel.setAlignmentX(CENTER_ALIGNMENT);
                center.add(goalLabel);
            }

            // Goal quantity
            if (!config.getGoal().getSubGoals().isEmpty()) {
                int qty = config.getGoal().getSubGoals().get(0).getRequiredQty();
                if (qty > 1) {
                    JLabel qtyLabel = styledLabel("×" + qty, AppFonts.caption(), AppColors.GOLD);
                    qtyLabel.setAlignmentX(CENTER_ALIGNMENT);
                    center.add(qtyLabel);
                }
            }

            center.add(Box.createRigidArea(new Dimension(0, 4)));

            // Difficulty
            JLabel diffLabel = styledLabel(config.getDifficulty(), AppFonts.caption(),
                getDifficultyColor(config.getDifficulty()));
            diffLabel.setAlignmentX(CENTER_ALIGNMENT);
            center.add(diffLabel);

            // Time
            int t = config.getTimeLimitSeconds();
            JLabel timeLabel = styledLabel("⏱ " + (t / 60) + ":" + String.format("%02d", t % 60),
                AppFonts.caption(), AppColors.TEXT_SECONDARY);
            timeLabel.setAlignmentX(CENTER_ALIGNMENT);
            center.add(timeLabel);
        }
        card.add(center, BorderLayout.CENTER);

        // Bottom: stars + best stats
        JPanel bottom = new JPanel(new BorderLayout(0, 2));
        bottom.setOpaque(false);

        if (unlocked && completed) {
            // Vector Stars
            JPanel starRow = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    int starSize = 16;
                    int gap = 4;
                    int totalW = 3 * starSize + 2 * gap;
                    int startX = (getWidth() - totalW) / 2;
                    for (int i = 0; i < 3; i++) {
                        Color color = i < stars ? AppColors.GOLD : AppColors.withAlpha(AppColors.TEXT_TERTIARY, 60);
                        GameIconRenderer.drawIcon(g2, GameIconRenderer.IconType.STAR, startX + i * (starSize + gap), 0, starSize, color);
                    }
                    g2.dispose();
                }
            };
            starRow.setOpaque(false);
            starRow.setPreferredSize(new Dimension(80, 20));
            bottom.add(starRow, BorderLayout.NORTH);

            // Best time
            if (stats[2] > 0) {
                int bestTime = stats[2];
                JLabel bestLabel = styledLabel("Best: " + (bestTime / 60) + ":" + String.format("%02d", bestTime % 60),
                    AppFonts.caption(), AppColors.TEXT_TERTIARY);
                bestLabel.setHorizontalAlignment(SwingConstants.CENTER);
                bottom.add(bestLabel, BorderLayout.CENTER);
            }
        } else if (unlocked && !completed) {
            JLabel playLabel = styledLabel("Tap to play!", AppFonts.caption(), AppColors.TEXT_SECONDARY);
            playLabel.setHorizontalAlignment(SwingConstants.CENTER);
            bottom.add(playLabel, BorderLayout.CENTER);
        }
        card.add(bottom, BorderLayout.SOUTH);

        return card;
    }

    private Color getDifficultyColor(String difficulty) {
        return switch (difficulty) {
            case "Easy"   -> AppColors.SUCCESS;
            case "Medium" -> AppColors.GOLD;
            case "Hard"   -> AppColors.WARNING;
            case "Expert" -> AppColors.ERROR;
            default       -> AppColors.TEXT_SECONDARY;
        };
    }
}
