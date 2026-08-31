package com.mergemanor.ui.screens;

import com.mergemanor.model.Player;
import com.mergemanor.ui.MainFrame;
import com.mergemanor.ui.ScreenManager;
import com.mergemanor.ui.components.ManorButton;
import com.mergemanor.ui.components.VectorIconLabel;
import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;
import com.mergemanor.util.GameIconRenderer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Main Menu screen redesigned to match the Figma design:
 * - Warm chocolate radial background (from BaseScreen)
 * - Top-left: player avatar chip | Top-right: trophy/medal/settings icon buttons
 * - Center: "WELCOME BACK" / "MERGE MANOR" / "RESTORE · MERGE · TRIUMPH"
 * - Glowing castle circle icon
 * - Large golden ▶ PLAY pill button
 * - Outlined Leaderboard + Achievements buttons
 * - Bottom: 4-card stats bar (Levels Done, Total Stars, Best Score, Rank)
 * - Floating decorative item icons in background
 */
public class MainMenuScreen extends BaseScreen implements ScreenManager.Refreshable {

    private JLabel playerNameLabel;
    private JLabel starsChipLabel;
    private JPanel avatarPanel;

    // Stats bar value labels (updated on each onShow())
    private JLabel levelsDoneVal;
    private JLabel totalStarsVal;
    private JLabel bestScoreVal;
    private JLabel rankVal;

    public MainMenuScreen() {
        buildUI();
    }

    @Override
    public void onShow() {
        updatePlayerSummary();
    }

    private void buildUI() {
        setLayout(new BorderLayout(0, 0));

        // ── Floating background decorative icons ────────────────────────────
        // We use a layered pane for decorative floating items
        JLayeredPane layered = new JLayeredPane();
        layered.setOpaque(false);

        // Main content on layer 0
        JPanel mainContent = new JPanel(new BorderLayout(0, 0));
        mainContent.setOpaque(false);

        // ── TOP BAR (player chip left + icon buttons right) ─────────────────
        JPanel topBar = buildTopBar();
        mainContent.add(topBar, BorderLayout.NORTH);

        // ── CENTER CONTENT ───────────────────────────────────────────────────
        JPanel centerPanel = buildCenterPanel();
        mainContent.add(centerPanel, BorderLayout.CENTER);

        // ── BOTTOM STATS BAR ─────────────────────────────────────────────────
        JPanel statsBar = buildStatsBar();
        mainContent.add(statsBar, BorderLayout.SOUTH);

        add(mainContent, BorderLayout.CENTER);
    }

    // ── Top Bar ───────────────────────────────────────────────────────────────

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(0, 0));
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(16, 20, 8, 20));

        // ── Player chip (left) ────────────────────────────────────────────────
        JPanel chipPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Dark pill bg
                g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 200));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 150));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight()));
                g2.dispose();
            }
        };
        chipPanel.setOpaque(false);
        chipPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        chipPanel.setPreferredSize(new Dimension(200, 46));

        // Gold coin avatar circle
        avatarPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Gold coin circle
                GradientPaint gp = new GradientPaint(0, 0, AppColors.GOLD_LIGHT, getWidth(), getHeight(), AppColors.GOLD_DARK);
                g2.setPaint(gp);
                g2.fill(new Ellipse2D.Float(0, 0, getWidth() - 1, getHeight() - 1));
                g2.setColor(AppColors.GOLD_DARK);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new Ellipse2D.Float(0, 0, getWidth() - 1, getHeight() - 1));
                Player player = MainFrame.getInstance().getCurrentPlayer();
                if (player != null) {
                    GameIconRenderer.drawAvatar(g2, player.getAvatarIndex(), 2, 2, getWidth() - 4, AppColors.BTN_PRIMARY_TEXT);
                }
                g2.dispose();
            }
        };
        avatarPanel.setPreferredSize(new Dimension(32, 32));
        avatarPanel.setOpaque(false);

        // Name + stars + points column
        JPanel nameCol = new JPanel();
        nameCol.setOpaque(false);
        nameCol.setLayout(new BoxLayout(nameCol, BoxLayout.Y_AXIS));

        playerNameLabel = styledLabel("Player", AppFonts.bodyBold(), AppColors.TEXT_PRIMARY);
        starsChipLabel = styledLabel("★ 0  ·  0 pts", AppFonts.bodySmall(), AppColors.GOLD);

        nameCol.add(playerNameLabel);
        nameCol.add(starsChipLabel);

        chipPanel.add(avatarPanel);
        chipPanel.add(nameCol);
        chipPanel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chipPanel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                ScreenManager.getInstance().navigate(ScreenManager.Screen.PROFILE);
            }
        });

        bar.add(chipPanel, BorderLayout.WEST);

        // ── Icon buttons (right) ──────────────────────────────────────────────
        JPanel iconPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        iconPanel.setOpaque(false);

        ManorButton trophyBtn = new ManorButton("🏆", "Leaderboard", ManorButton.Style.ICON);
        trophyBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.LEADERBOARD));

        ManorButton medalBtn = new ManorButton("🏅", "Achievements", ManorButton.Style.ICON);
        medalBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.ACHIEVEMENTS));

        ManorButton settingsBtn = new ManorButton("⚙", "Settings", ManorButton.Style.ICON);
        settingsBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.SETTINGS));

        iconPanel.add(trophyBtn);
        iconPanel.add(medalBtn);
        iconPanel.add(settingsBtn);

        bar.add(iconPanel, BorderLayout.EAST);
        return bar;
    }

    // ── Center Panel ──────────────────────────────────────────────────────────

    private JPanel buildCenterPanel() {
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBorder(new EmptyBorder(10, 40, 10, 40));

        // ── "WELCOME BACK" spaced caps ────────────────────────────────────────
        JLabel welcomeLabel = new JLabel("W E L C O M E   B A C K");
        welcomeLabel.setFont(AppFonts.body().deriveFont(Font.PLAIN, 13f));
        welcomeLabel.setForeground(AppColors.withAlpha(AppColors.GOLD, 190));
        welcomeLabel.setAlignmentX(CENTER_ALIGNMENT);
        welcomeLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // ── "MERGE MANOR" large display title ────────────────────────────────
        JLabel titleLabel = new JLabel("<html><div style='text-align:center'><span style='font-size:52px'>MERGE</span><br><span style='font-size:52px'>MANOR</span></div></html>") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        titleLabel.setFont(AppFonts.displayLarge().deriveFont(Font.BOLD, 60f));
        titleLabel.setForeground(AppColors.GOLD);
        titleLabel.setAlignmentX(CENTER_ALIGNMENT);
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // ── Subtitle "RESTORE · MERGE · TRIUMPH" ─────────────────────────────
        JLabel subtitleLabel = new JLabel("—  RESTORE  ·  MERGE  ·  TRIUMPH  —");
        subtitleLabel.setFont(AppFonts.bodySmall().deriveFont(Font.PLAIN, 11f));
        subtitleLabel.setForeground(AppColors.withAlpha(AppColors.TEXT_SECONDARY, 180));
        subtitleLabel.setAlignmentX(CENTER_ALIGNMENT);
        subtitleLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // ── Castle glowing circle ─────────────────────────────────────────────
        JPanel castleCircle = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int cx = getWidth() / 2, cy = getHeight() / 2, r = Math.min(getWidth(), getHeight()) / 2 - 4;
                // Outer gold glow rings
                for (int i = 3; i >= 1; i--) {
                    g2.setColor(AppColors.withAlpha(AppColors.GOLD_DARK, 18 * i));
                    g2.fill(new Ellipse2D.Float(cx - r - i * 6, cy - r - i * 6, (r + i * 6) * 2, (r + i * 6) * 2));
                }
                // Dark circle background
                g2.setColor(AppColors.FIGMA_BG_EDGE);
                g2.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
                // Gold ring
                g2.setColor(AppColors.GOLD_BORDER);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
                // Castle icon
                GameIconRenderer.drawIcon(g2, GameIconRenderer.IconType.HOME,
                    cx - r / 2 + 3, cy - r / 2 + 3, r - 6, AppColors.GOLD);
                g2.dispose();
            }
        };
        castleCircle.setOpaque(false);
        castleCircle.setPreferredSize(new Dimension(100, 100));
        castleCircle.setMinimumSize(new Dimension(100, 100));
        castleCircle.setMaximumSize(new Dimension(100, 100));
        castleCircle.setAlignmentX(CENTER_ALIGNMENT);

        // ── PLAY button (large gold pill) ─────────────────────────────────────
        ManorButton playBtn = new ManorButton("▶  PLAY", ManorButton.Style.PRIMARY);
        playBtn.setPreferredSize(new Dimension(220, 54));
        playBtn.setMinimumSize(new Dimension(220, 54));
        playBtn.setMaximumSize(new Dimension(220, 54));
        playBtn.setFont(AppFonts.displaySmall());
        playBtn.setAlignmentX(CENTER_ALIGNMENT);
        playBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.STAGE_SELECT));

        // ── Secondary nav row (Leaderboard | Achievements) ───────────────────
        JPanel navRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        navRow.setOpaque(false);
        navRow.setMaximumSize(new Dimension(400, 50));
        navRow.setAlignmentX(CENTER_ALIGNMENT);

        ManorButton lbBtn = new ManorButton("🏆  Leaderboard", ManorButton.Style.OUTLINED);
        lbBtn.setPreferredSize(new Dimension(168, 42));
        lbBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.LEADERBOARD));

        ManorButton achBtn = new ManorButton("🏅  Achievements", ManorButton.Style.OUTLINED);
        achBtn.setPreferredSize(new Dimension(180, 42));
        achBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.ACHIEVEMENTS));

        navRow.add(lbBtn);
        navRow.add(achBtn);

        // ── Assemble center column ─────────────────────────────────────────────
        center.add(Box.createVerticalGlue());
        center.add(welcomeLabel);
        center.add(Box.createRigidArea(new Dimension(0, 8)));
        center.add(titleLabel);
        center.add(Box.createRigidArea(new Dimension(0, 6)));
        center.add(subtitleLabel);
        center.add(Box.createRigidArea(new Dimension(0, 22)));
        center.add(castleCircle);
        center.add(Box.createRigidArea(new Dimension(0, 24)));
        center.add(playBtn);
        center.add(Box.createRigidArea(new Dimension(0, 12)));
        center.add(navRow);
        center.add(Box.createVerticalGlue());

        return center;
    }

    // ── Stats Bar ─────────────────────────────────────────────────────────────

    private JPanel buildStatsBar() {
        JPanel bar = new JPanel(new GridLayout(1, 4, 12, 0));
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(6, 30, 22, 30));
        bar.setPreferredSize(new Dimension(900, 92));

        // Levels Done
        String[][] stats = {
            {"📋", "LEVELS DONE", "0 / 50"},
            {"⭐", "TOTAL STARS", "0"},
            {"🎯", "BEST SCORE", "0"},
            {"🏅", "RANK", "#—"},
        };

        JLabel[] valLabels = new JLabel[4];

        for (int i = 0; i < stats.length; i++) {
            final int idx = i;
            JPanel card = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    // Dark warm card background
                    g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 210));
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                    g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 90));
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 14, 14));
                    g2.dispose();
                }
            };
            card.setOpaque(false);
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBorder(new EmptyBorder(8, 12, 8, 12));

            // Icon row
            JPanel iconRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
            iconRow.setOpaque(false);
            iconRow.setMaximumSize(new Dimension(Short.MAX_VALUE, 20));
            iconRow.setAlignmentX(CENTER_ALIGNMENT);
 
            GameIconRenderer.IconType iconType = switch(i) {
                case 0 -> GameIconRenderer.IconType.STATISTICS;
                case 1 -> GameIconRenderer.IconType.STAR;
                case 2 -> GameIconRenderer.IconType.SCORE;
                case 3 -> GameIconRenderer.IconType.MEDAL;
                default -> GameIconRenderer.IconType.NONE;
            };
            VectorIconLabel label = new VectorIconLabel(stats[i][1], iconType, AppColors.TEXT_TERTIARY);
            label.setFont(AppFonts.caption());
            label.setForeground(AppColors.TEXT_TERTIARY);
            label.setIconSize(12);
            label.setGap(4);
            iconRow.add(label);
 
            // Value
            JLabel valLbl = new JLabel(stats[i][2]);
            valLbl.setFont(AppFonts.bodyBold().deriveFont(Font.BOLD, 20f));
            valLbl.setForeground(AppColors.PARCHMENT);
            valLbl.setAlignmentX(CENTER_ALIGNMENT);
            valLbl.setHorizontalAlignment(SwingConstants.CENTER);
            valLabels[idx] = valLbl;
 
            card.add(Box.createVerticalGlue());
            card.add(iconRow);
            card.add(Box.createRigidArea(new Dimension(0, 4)));
            card.add(valLbl);
            card.add(Box.createVerticalGlue());

            bar.add(card);
        }

        // Store references for update
        levelsDoneVal = valLabels[0];
        totalStarsVal = valLabels[1];
        bestScoreVal  = valLabels[2];
        rankVal       = valLabels[3];

        return bar;
    }

    // ── Player summary update ─────────────────────────────────────────────────

    private void updatePlayerSummary() {
        Player player = MainFrame.getInstance().getCurrentPlayer();
        if (player == null) return;

        playerNameLabel.setText(player.getName());
        starsChipLabel.setText("★ " + player.getTotalStars() + "  ·  " + player.getTotalScore() + " pts");
        avatarPanel.repaint();

        // Stats bar
        int levDone = player.getLevelsCompleted();
        levelsDoneVal.setText(levDone + " / 50");
        totalStarsVal.setText(String.valueOf(player.getTotalStars()));
        bestScoreVal.setText(String.format("%,d", player.getTotalScore()));
        rankVal.setText("#" + (player.getId() > 0 ? player.getId() : "—"));
    }
}
