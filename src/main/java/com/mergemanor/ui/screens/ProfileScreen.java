package com.mergemanor.ui.screens;

import com.mergemanor.model.Player;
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

/**
 * Player profile screen with stats, progress dashboard, and custom vector avatar.
 */
public class ProfileScreen extends BaseScreen implements ScreenManager.Refreshable {

    private JPanel statsGrid;
    private JLabel nameLabel, stageLabel, restorationTitleLabel;
    private JPanel avatarPanel;
    private JPanel badgesPanel;

    public ProfileScreen() {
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
        
        JLabel titleLabel = styledLabel("Player Profile", AppFonts.displayMedium(), AppColors.GOLD);
        topBar.add(titleLabel, BorderLayout.WEST);

        ManorButton backBtn = new ManorButton("← Back", ManorButton.Style.SECONDARY);
        backBtn.addActionListener(e -> {
            if (ScreenManager.getInstance().getPreviousScreen() == ScreenManager.Screen.GAMEPLAY) {
                ScreenManager.getInstance().navigate(ScreenManager.Screen.GAMEPLAY);
            } else {
                ScreenManager.getInstance().navigate(ScreenManager.Screen.MAIN_MENU);
            }
        });
        topBar.add(backBtn, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridLayout(1, 2, 20, 0));
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(10, 40, 40, 40));

        content.add(buildAvatarCard());

        statsGrid = new JPanel(new GridLayout(0, 2, 12, 12));
        statsGrid.setOpaque(false);
        content.add(statsGrid);

        add(content, BorderLayout.CENTER);
    }

    private JPanel buildAvatarCard() {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Premium background card gradient
                GradientPaint gp = new GradientPaint(0, 0, AppColors.CHOCOLATE_BROWN,
                                                     0, getHeight(), AppColors.CHOCOLATE_DARK);
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.setColor(AppColors.GOLD_BORDER);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 20, 20));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(30, 20, 30, 20));

        Player player = MainFrame.getInstance().getCurrentPlayer();

        // Custom Vector Avatar Panel
        avatarPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Player p = MainFrame.getInstance().getCurrentPlayer();
                if (p != null) {
                    GameIconRenderer.drawAvatar((Graphics2D) g, p.getAvatarIndex(), 0, 0, getWidth(), AppColors.GOLD);
                }
            }
        };
        avatarPanel.setPreferredSize(new Dimension(96, 96));
        avatarPanel.setMinimumSize(new Dimension(96, 96));
        avatarPanel.setMaximumSize(new Dimension(96, 96));
        avatarPanel.setOpaque(false);
        avatarPanel.setAlignmentX(CENTER_ALIGNMENT);
        card.add(avatarPanel);
        card.add(Box.createRigidArea(new Dimension(0, 16)));

        nameLabel = styledLabel(player != null ? player.getName() : "Player", AppFonts.displaySmall(), AppColors.PARCHMENT);
        nameLabel.setAlignmentX(CENTER_ALIGNMENT);
        card.add(nameLabel);
 
        card.add(Box.createRigidArea(new Dimension(0, 4)));
 
        restorationTitleLabel = styledLabel("Apprentice Builder", AppFonts.bodyBold(), AppColors.GOLD);
        restorationTitleLabel.setAlignmentX(CENTER_ALIGNMENT);
        card.add(restorationTitleLabel);

        card.add(Box.createRigidArea(new Dimension(0, 4)));
 
        stageLabel = styledLabel("Stage 1 — Manor Entrance", AppFonts.body(), AppColors.TEXT_SECONDARY);
        stageLabel.setAlignmentX(CENTER_ALIGNMENT);
        card.add(stageLabel);
 
        card.add(Box.createRigidArea(new Dimension(0, 24)));

        // Overall progress bar
        JLabel progTitle = styledLabel("Overall Completion", AppFonts.bodyBold(), AppColors.PARCHMENT);
        progTitle.setAlignmentX(CENTER_ALIGNMENT);
        card.add(progTitle);
        card.add(Box.createRigidArea(new Dimension(0, 8)));

        ManorProgressBar progBar = new ManorProgressBar(AppColors.GOLD, AppColors.SURFACE_CARD);
        progBar.setPreferredSize(new Dimension(180, 18));
        progBar.setMaximumSize(new Dimension(240, 18));
        progBar.setAlignmentX(CENTER_ALIGNMENT);
        if (player != null) {
            progBar.setProgress(player.getLevelsCompleted(), 50);
        }
        card.add(progBar);
 
        card.add(Box.createRigidArea(new Dimension(0, 20)));
        
        JLabel badgesTitle = styledLabel("Unlocked Badges", AppFonts.bodyBold(), AppColors.PARCHMENT);
        badgesTitle.setAlignmentX(CENTER_ALIGNMENT);
        card.add(badgesTitle);
        card.add(Box.createRigidArea(new Dimension(0, 8)));

        badgesPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        badgesPanel.setOpaque(false);
        badgesPanel.setMaximumSize(new Dimension(240, 140)); // Increased height from 80 to 140 to allow full wrapping rows
        badgesPanel.setAlignmentX(CENTER_ALIGNMENT);
        card.add(badgesPanel);

        return card;
    }

    private void refreshStats() {
        if (statsGrid == null) return;
        statsGrid.removeAll();

        Player p = MainFrame.getInstance().getCurrentPlayer();
        if (p == null) {
            statsGrid.revalidate();
            return;
        }

        // Update labels
        if (nameLabel != null) nameLabel.setText(p.getName());
        if (restorationTitleLabel != null) {
            restorationTitleLabel.setText(getRestorationTitle(p.getLevelsCompleted()));
        }
        if (stageLabel != null) {
            var stage = ScreenManager.getInstance().getConfigurator().getStage(p.getCurrentStage());
            if (stage != null) {
                stageLabel.setText("Stage " + p.getCurrentStage() + " — " + stage.getStageName());
            }
        }
        if (avatarPanel != null) {
            avatarPanel.repaint();
        }

        // Load achievements in background
        final int playerId = p.getId();
        SwingWorker<java.util.List<com.mergemanor.model.Achievement>, Void> worker = new SwingWorker<>() {
            @Override
            protected java.util.List<com.mergemanor.model.Achievement> doInBackground() {
                return ScreenManager.getInstance().getAchievementDAO().loadAchievements(playerId);
            }
            @Override
            protected void done() {
                try {
                    updateUnlockedBadges(get());
                } catch (Exception ex) {
                    /* ignore */
                }
            }
        };
        worker.execute();

        String[][] stats = {
            { "Total Stars Earned",      String.valueOf(p.getTotalStars()) },
            { "Total Score Achieved",    String.valueOf(p.getTotalScore()) },
            { "Total Merges Performed",  String.valueOf(p.getTotalMerges()) },
            { "Levels Completed",        p.getLevelsCompleted() + " / 50" },
            { "Current Stage Reach",     "Stage " + p.getCurrentStage() },
            { "Current Level Node",      "Level " + p.getCurrentLevel() },
        };

        for (String[] stat : stats) {
            JPanel statCard = new JPanel(new BorderLayout(14, 0)) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(AppColors.SURFACE_CARD);
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                    
                    g2.setColor(AppColors.SEPARATOR);
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 12, 12));
                    g2.dispose();
                }
            };
            statCard.setOpaque(false);
            statCard.setBorder(new EmptyBorder(12, 16, 12, 16));

            GameIconRenderer.IconType type = switch (stat[0]) {
                case "Total Stars Earned"     -> GameIconRenderer.IconType.STAR;
                case "Total Score Achieved"   -> GameIconRenderer.IconType.SCORE;
                case "Total Merges Performed" -> GameIconRenderer.IconType.MOVES;
                case "Levels Completed"       -> GameIconRenderer.IconType.STATISTICS;
                case "Current Stage Reach"    -> GameIconRenderer.IconType.HOME;
                case "Current Level Node"     -> GameIconRenderer.IconType.PLAY;
                default -> GameIconRenderer.IconType.NONE;
            };

            JPanel iconBubble = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(AppColors.SURFACE);
                    g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                    g2.setColor(AppColors.SEPARATOR);
                    g2.drawOval(0, 0, getWidth() - 1, getHeight() - 1);
                    GameIconRenderer.drawIcon(g2, type, getWidth() / 4, getHeight() / 4, getWidth() / 2, AppColors.GOLD);
                    g2.dispose();
                }
            };
            iconBubble.setPreferredSize(new Dimension(36, 36));
            iconBubble.setOpaque(false);
            statCard.add(iconBubble, BorderLayout.WEST);

            JPanel textGroup = new JPanel(new GridLayout(2, 1, 0, 2));
            textGroup.setOpaque(false);

            JLabel keyLabel = styledLabel(stat[0], AppFonts.caption(), AppColors.TEXT_TERTIARY);
            JLabel valLabel = styledLabel(stat[1], AppFonts.bodyBold(), AppColors.PARCHMENT);
            textGroup.add(keyLabel);
            textGroup.add(valLabel);

            statCard.add(textGroup, BorderLayout.CENTER);
            statsGrid.add(statCard);
        }

        statsGrid.revalidate();
        statsGrid.repaint();
    }

    private String getRestorationTitle(int levelsCompleted) {
        if (levelsCompleted >= 50) return "Manor Lord";
        if (levelsCompleted >= 40) return "Grand Designer";
        if (levelsCompleted >= 30) return "Estate Architect";
        if (levelsCompleted >= 20) return "Renovation Expert";
        if (levelsCompleted >= 10) return "Manor Restorer";
        return "Apprentice Builder";
    }

    private void updateUnlockedBadges(java.util.List<com.mergemanor.model.Achievement> list) {
        if (badgesPanel == null) return;
        badgesPanel.removeAll();

        int count = 0;
        for (com.mergemanor.model.Achievement a : list) {
            if (a.isUnlocked()) {
                count++;
            }
        }

        // Dynamically compute badge size based on amount unlocked so they always fit cleanly
        final int badgeSize = count <= 5 ? 44 : count <= 10 ? 36 : 30;

        for (com.mergemanor.model.Achievement a : list) {
            if (a.isUnlocked()) {
                final com.mergemanor.model.Achievement achievement = a;
                JPanel singleBadge = new JPanel() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        
                        String diff = achievement.getDifficulty() != null ? achievement.getDifficulty() : "Easy";
                        Color color = diff.equals("Difficult") ? AppColors.GOLD :
                                      diff.equals("Medium") ? new Color(0xC0, 0xC0, 0xC0) :
                                      new Color(0xCD, 0x7F, 0x32);
                                      
                        g2.setColor(AppColors.withAlpha(color, 40));
                        
                        int w = getWidth(), h = getHeight();
                        if (diff.equals("Difficult")) {
                            // Royal Hexagon Shield for Difficult achievements
                            Polygon hex = new Polygon();
                            hex.addPoint(w / 2, 0);
                            hex.addPoint(w - 1, h / 4);
                            hex.addPoint(w - 1, h * 3 / 4);
                            hex.addPoint(w / 2, h - 1);
                            hex.addPoint(0, h * 3 / 4);
                            hex.addPoint(0, h / 4);
                            g2.fill(hex);
                            g2.setColor(color);
                            g2.setStroke(new BasicStroke(1.2f));
                            g2.draw(hex);
                        } else if (diff.equals("Medium")) {
                            // Rounded Square for Medium achievements
                            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 6, 6));
                            g2.setColor(color);
                            g2.setStroke(new BasicStroke(1.2f));
                            g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 6, 6));
                        } else {
                            // Circle for Easy achievements
                            g2.fillOval(0, 0, w - 1, h - 1);
                            g2.setColor(color);
                            g2.setStroke(new BasicStroke(1.2f));
                            g2.drawOval(0, 0, w - 1, h - 1);
                        }
                        
                        // Icon inside the badge
                        GameIconRenderer.IconType iconType = getIconTypeForKey(achievement.getKey());
                        GameIconRenderer.drawIcon(g2, iconType, getWidth() / 4, getHeight() / 4, getWidth() / 2, color);
                        g2.dispose();
                    }
                };
                singleBadge.setPreferredSize(new Dimension(badgeSize, badgeSize));
                singleBadge.setOpaque(false);
                singleBadge.setToolTipText(a.getTitle() + " — " + a.getDescription() + " (Click for info)");
                singleBadge.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                singleBadge.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override
                    public void mouseClicked(java.awt.event.MouseEvent e) {
                        showBadgeDetails(achievement);
                    }
                });
                badgesPanel.add(singleBadge);
            }
        }

        if (count == 0) {
            JLabel noBadges = styledLabel("No badges unlocked yet", AppFonts.caption(), AppColors.TEXT_TERTIARY);
            noBadges.setAlignmentX(CENTER_ALIGNMENT);
            badgesPanel.add(noBadges);
        }

        badgesPanel.revalidate();
        badgesPanel.repaint();
    }

    private void showBadgeDetails(com.mergemanor.model.Achievement a) {
        JDialog dialog = new JDialog(MainFrame.getInstance(), "Badge Details", true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));
        
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.SURFACE_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.setColor(AppColors.GOLD_BORDER);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));
                g2.dispose();
            }
        };
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        
        // Badge Icon Panel inside details dialog
        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                String diff = a.getDifficulty() != null ? a.getDifficulty() : "Easy";
                Color color = diff.equals("Difficult") ? AppColors.GOLD :
                              diff.equals("Medium") ? new Color(0xC0, 0xC0, 0xC0) :
                              new Color(0xCD, 0x7F, 0x32);
                              
                g2.setColor(AppColors.withAlpha(color, 40));
                
                int w = getWidth(), h = getHeight();
                if (diff.equals("Difficult")) {
                    Polygon hex = new Polygon();
                    hex.addPoint(w / 2, 0);
                    hex.addPoint(w - 1, h / 4);
                    hex.addPoint(w - 1, h * 3 / 4);
                    hex.addPoint(w / 2, h - 1);
                    hex.addPoint(0, h * 3 / 4);
                    hex.addPoint(0, h / 4);
                    g2.fill(hex);
                    g2.setColor(color);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(hex);
                } else if (diff.equals("Medium")) {
                    g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 10, 10));
                    g2.setColor(color);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 10, 10));
                } else {
                    g2.fillOval(0, 0, w - 1, h - 1);
                    g2.setColor(color);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.drawOval(0, 0, w - 1, h - 1);
                }
                
                GameIconRenderer.drawIcon(g2, getIconTypeForKey(a.getKey()), getWidth() / 4, getHeight() / 4, getWidth() / 2, color);
                g2.dispose();
            }
        };
        iconPanel.setPreferredSize(new Dimension(64, 64));
        iconPanel.setMaximumSize(new Dimension(64, 64));
        iconPanel.setOpaque(false);
        iconPanel.setAlignmentX(CENTER_ALIGNMENT);
        panel.add(iconPanel);
        panel.add(Box.createRigidArea(new Dimension(0, 16)));
        
        JLabel title = styledLabel(a.getTitle(), AppFonts.displaySmall(), AppColors.GOLD);
        title.setAlignmentX(CENTER_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createRigidArea(new Dimension(0, 8)));
        
        JLabel desc = styledLabel("<html><center>" + a.getDescription() + "</center></html>", AppFonts.body(), AppColors.TEXT_PRIMARY);
        desc.setAlignmentX(CENTER_ALIGNMENT);
        desc.setHorizontalAlignment(SwingConstants.CENTER);
        desc.setPreferredSize(new Dimension(280, 50));
        desc.setMaximumSize(new Dimension(280, 50));
        panel.add(desc);
        panel.add(Box.createRigidArea(new Dimension(0, 16)));
        
        ManorButton closeBtn = new ManorButton("Close", ManorButton.Style.PRIMARY);
        closeBtn.setAlignmentX(CENTER_ALIGNMENT);
        closeBtn.addActionListener(ev -> dialog.dispose());
        panel.add(closeBtn);
        
        dialog.add(panel);
        dialog.pack();
        dialog.setSize(new Dimension(340, 260));
        dialog.setLocationRelativeTo(MainFrame.getInstance());
        dialog.setVisible(true);
    }

    private GameIconRenderer.IconType getIconTypeForKey(String key) {
        return switch (key) {
            case com.mergemanor.model.Achievement.FIRST_MERGE -> GameIconRenderer.IconType.PLAY;
            case com.mergemanor.model.Achievement.SPEED_RUNNER -> GameIconRenderer.IconType.TIMER;
            case com.mergemanor.model.Achievement.MASTER_MERGER -> GameIconRenderer.IconType.MOVES;
            case com.mergemanor.model.Achievement.THREE_STAR_CHAMP -> GameIconRenderer.IconType.STAR;
            case com.mergemanor.model.Achievement.MANOR_EXPERT -> GameIconRenderer.IconType.HOME;
            case com.mergemanor.model.Achievement.GRAND_MASTER -> GameIconRenderer.IconType.TROPHY;
            case com.mergemanor.model.Achievement.PERFECT_RUN -> GameIconRenderer.IconType.ACHIEVEMENTS;
            case com.mergemanor.model.Achievement.COMBO_KING -> GameIconRenderer.IconType.SCORE;
            case com.mergemanor.model.Achievement.HINT_FREE -> GameIconRenderer.IconType.HINT;
            case com.mergemanor.model.Achievement.COMPLETE_ALL -> GameIconRenderer.IconType.MEDAL;
            case com.mergemanor.model.Achievement.COMBO_LEGEND -> GameIconRenderer.IconType.SCORE;
            case com.mergemanor.model.Achievement.SCORE_TYCOON -> GameIconRenderer.IconType.STAR;
            case com.mergemanor.model.Achievement.STAGE_CONQUEROR -> GameIconRenderer.IconType.HOME;
            case com.mergemanor.model.Achievement.UNDAUNTED -> GameIconRenderer.IconType.UNDO;
            default -> GameIconRenderer.IconType.MEDAL;
        };
    }
}
