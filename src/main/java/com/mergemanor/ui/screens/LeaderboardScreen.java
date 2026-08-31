package com.mergemanor.ui.screens;

import com.mergemanor.model.LeaderboardEntry;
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
import java.util.List;

/**
 * Leaderboard screen with Overall, Level, Today, and All-Time filters.
 * Shows top-3 podium and ranked rows.
 */
public class LeaderboardScreen extends BaseScreen implements ScreenManager.Refreshable {

    private JPanel contentPanel;
    private String activeFilter = "All-Time";
    private Integer selectedStage = null;
    private Integer selectedLevel = null;

    public LeaderboardScreen() {
        buildUI();
    }

    @Override
    public void onShow() {
        loadLeaderboard(activeFilter);
    }

    private void buildUI() {
        removeAll();
        setLayout(new BorderLayout());

        // Header panel containing the Top Bar, Filter Tabs, and Sub-filters
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        // Top bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(20, 40, 10, 40));

        JLabel title = styledLabel("Leaderboard", AppFonts.displayMedium(), AppColors.GOLD);
        topBar.add(title, BorderLayout.WEST);

        ManorButton backBtn = new ManorButton("← Back", ManorButton.Style.SECONDARY);
        backBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.MAIN_MENU));
        topBar.add(backBtn, BorderLayout.EAST);
        header.add(topBar);

        // Filter tabs
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        filterRow.setOpaque(false);
        filterRow.setBorder(new EmptyBorder(0, 40, 6, 40));
        String[] filters = { "Today", "Weekly", "All-Time" };
        for (String f : filters) {
            ManorButton btn = new ManorButton(f,
                f.equals(activeFilter) ? ManorButton.Style.PRIMARY : ManorButton.Style.GHOST);
            btn.addActionListener(e -> {
                activeFilter = f;
                buildUI();
                loadLeaderboard(f);
                revalidate();
                repaint();
            });
            filterRow.add(btn);
        }
        header.add(filterRow);

        // Stage / Level dropdown selector
        JPanel dropdownRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        dropdownRow.setOpaque(false);
        dropdownRow.setBorder(new EmptyBorder(4, 40, 14, 40));
        JLabel levelLabel = styledLabel("Filter by Level:", AppFonts.bodyBold(), AppColors.PARCHMENT);
        dropdownRow.add(levelLabel);

        UIManager.put("ComboBox.focus", AppColors.GOLD);
        UIManager.put("ComboBox.focusColor", AppColors.GOLD);
        UIManager.put("ComboBox.selectionBackground", new Color(0, 0, 0, 0));

        JComboBox<String> levelCombo = new JComboBox<>();
        levelCombo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton btn = super.createArrowButton();
                btn.setFocusable(false);
                btn.setBorder(BorderFactory.createEmptyBorder());
                btn.setContentAreaFilled(false);
                btn.setBackground(AppColors.SURFACE_CARD);
                btn.setFocusPainted(false);
                return btn;
            }
        });
        levelCombo.setFont(AppFonts.body().deriveFont(Font.BOLD, 13f));
        levelCombo.setForeground(AppColors.GOLD);
        levelCombo.setBackground(AppColors.SURFACE_CARD);
        levelCombo.setOpaque(true);
        levelCombo.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(AppColors.GOLD_BORDER, 1, true),
            BorderFactory.createEmptyBorder(2, 8, 2, 8)
        ));
        levelCombo.setPreferredSize(new Dimension(220, 32));
        levelCombo.setFocusable(false);

        levelCombo.addItem("All Levels (Total Points)");
        int selectedIndex = 0;
        int index = 1;
        for (int s = 1; s <= 10; s++) {
            for (int l = 1; l <= 5; l++) {
                String item = "Stage " + s + " - Level " + l;
                levelCombo.addItem(item);
                if (selectedStage != null && selectedStage == s && selectedLevel != null && selectedLevel == l) {
                    selectedIndex = index;
                }
                index++;
            }
        }
        levelCombo.setSelectedIndex(selectedIndex);

        levelCombo.addActionListener(e -> {
            String selected = (String) levelCombo.getSelectedItem();
            if (selected == null || selected.startsWith("All Levels")) {
                selectedStage = null;
                selectedLevel = null;
            } else {
                String[] parts = selected.split(" - ");
                int sNum = Integer.parseInt(parts[0].replace("Stage ", "").trim());
                int lNum = Integer.parseInt(parts[1].replace("Level ", "").trim());
                selectedStage = sNum;
                selectedLevel = lNum;
            }
            loadLeaderboard(activeFilter);
        });

        // Apply Premium Custom JComboBox cell renderer
        levelCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setOpaque(true);
                
                if (index == -1) {
                    // Rendering inside the collapsed combo box itself
                    lbl.setFont(AppFonts.body().deriveFont(Font.BOLD, 13f));
                    lbl.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
                    lbl.setBackground(AppColors.SURFACE_CARD);
                    lbl.setForeground(AppColors.GOLD);
                } else {
                    // Rendering inside the dropdown list popup
                    lbl.setFont(AppFonts.body().deriveFont(13f));
                    lbl.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
                    if (isSelected) {
                        lbl.setBackground(AppColors.GOLD);
                        lbl.setForeground(AppColors.BTN_PRIMARY_TEXT);
                    } else {
                        lbl.setBackground(AppColors.CHOCOLATE_BROWN);
                        lbl.setForeground(AppColors.PARCHMENT);
                    }
                }
                return lbl;
            }
        });

        // Apply Premium Custom Combo Popup List colors via accessible child hack
        Object child = levelCombo.getAccessibleContext().getAccessibleChild(0);
        if (child instanceof javax.swing.plaf.basic.BasicComboPopup popup) {
            JList<?> list = popup.getList();
            list.setBackground(AppColors.CHOCOLATE_BROWN);
            list.setForeground(AppColors.PARCHMENT);
            list.setSelectionBackground(AppColors.GOLD);
            list.setSelectionForeground(AppColors.BTN_PRIMARY_TEXT);
            list.setBorder(BorderFactory.createLineBorder(AppColors.GOLD_BORDER, 1));
            popup.setBorder(BorderFactory.createLineBorder(AppColors.GOLD_BORDER, 1));

            // Custom-style the popup scrollbar to be dark-brown track with gold thumb and no buttons
            JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, list);
            if (scrollPane != null) {
                scrollPane.setBorder(null);
                scrollPane.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
                    @Override
                    protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
                        g.setColor(AppColors.CHOCOLATE_DARK);
                        g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
                    }
                    @Override
                    protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
                        g.setColor(AppColors.GOLD);
                        g.fillRect(thumbBounds.x, thumbBounds.y, thumbBounds.width, thumbBounds.height);
                    }
                    @Override
                    protected JButton createDecreaseButton(int orientation) {
                        return createZeroButton();
                    }
                    @Override
                    protected JButton createIncreaseButton(int orientation) {
                        return createZeroButton();
                    }
                    private JButton createZeroButton() {
                        JButton btn = new JButton();
                        btn.setPreferredSize(new Dimension(0, 0));
                        btn.setMinimumSize(new Dimension(0, 0));
                        btn.setMaximumSize(new Dimension(0, 0));
                        return btn;
                    }
                });
                scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
                scrollPane.getVerticalScrollBar().setBackground(AppColors.CHOCOLATE_DARK);
            }
        }

        dropdownRow.add(levelCombo);
        header.add(dropdownRow);
        
        add(header, BorderLayout.NORTH);

        // Content
        contentPanel = new JPanel() {
            @Override
            public Dimension getPreferredSize() {
                Dimension preferred = super.getPreferredSize();
                Container parent = getParent();
                if (parent instanceof JViewport) {
                    preferred.height = Math.max(preferred.height, parent.getHeight());
                }
                return preferred;
            }
        };
        contentPanel.setOpaque(false);
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBorder(new EmptyBorder(0, 60, 40, 60));

        JScrollPane scroll = new JScrollPane(contentPanel);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);
    }

    private void loadLeaderboard(String filter) {
        contentPanel.removeAll();
        contentPanel.revalidate();
        contentPanel.repaint();

        if (selectedStage == null) {
            // Load cumulative player score rankings when "All Levels" is selected
            if ("Today".equals(filter)) {
                SwingWorker<List<LeaderboardEntry>, Void> worker = new SwingWorker<>() {
                    @Override
                    protected List<LeaderboardEntry> doInBackground() {
                        return ScreenManager.getInstance().getLeaderboardDAO().getTodayCumulativeRankings(50);
                    }

                    @Override
                    protected void done() {
                        try {
                            List<LeaderboardEntry> entries = get();
                            renderEntries(entries);
                        } catch (Exception e) {
                            contentPanel.add(styledLabel("Could not load cumulative rankings.", AppFonts.body(), AppColors.TEXT_SECONDARY));
                            contentPanel.revalidate();
                        }
                    }
                };
                worker.execute();
            } else if ("Weekly".equals(filter)) {
                SwingWorker<List<LeaderboardEntry>, Void> worker = new SwingWorker<>() {
                    @Override
                    protected List<LeaderboardEntry> doInBackground() {
                        return ScreenManager.getInstance().getLeaderboardDAO().getWeeklyCumulativeRankings(50);
                    }

                    @Override
                    protected void done() {
                        try {
                            List<LeaderboardEntry> entries = get();
                            renderEntries(entries);
                        } catch (Exception e) {
                            contentPanel.add(styledLabel("Could not load cumulative rankings.", AppFonts.body(), AppColors.TEXT_SECONDARY));
                            contentPanel.revalidate();
                        }
                    }
                };
                worker.execute();
            } else {
                // "All-Time" displays global players' total cumulative score
                SwingWorker<List<com.mergemanor.model.Player>, Void> worker = new SwingWorker<>() {
                    @Override
                    protected List<com.mergemanor.model.Player> doInBackground() {
                        return ScreenManager.getInstance().getPlayerDAO().getPlayersRankedByTotalScore(50);
                    }

                    @Override
                    protected void done() {
                        try {
                            List<com.mergemanor.model.Player> players = get();
                            java.util.ArrayList<LeaderboardEntry> entries = new java.util.ArrayList<>();
                            for (com.mergemanor.model.Player p : players) {
                                LeaderboardEntry le = new LeaderboardEntry();
                                le.setPlayerId(p.getId());
                                le.setPlayerName(p.getName());
                                le.setScore((int) p.getTotalScore());
                                le.setStars(p.getTotalStars());
                                le.setStageNum(p.getCurrentStage());
                                le.setLevelNum(p.getCurrentLevel());
                                le.setMoves(p.getTotalMerges());
                                le.setCompletionTime(-1); // indicator for cumulative ranking
                                entries.add(le);
                            }
                            renderEntries(entries);
                        } catch (Exception e) {
                            contentPanel.add(styledLabel("Could not load cumulative rankings.", AppFonts.body(), AppColors.TEXT_SECONDARY));
                            contentPanel.revalidate();
                        }
                    }
                };
                worker.execute();
            }
        } else {
            // Load individual level run scores when a specific level is selected
            SwingWorker<List<LeaderboardEntry>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<LeaderboardEntry> doInBackground() {
                    return ScreenManager.getInstance().getLeaderboardDAO().getFilteredEntries(
                        selectedStage, selectedLevel, filter, 50
                    );
                }

                @Override
                protected void done() {
                    try {
                        List<LeaderboardEntry> entries = get();
                        renderEntries(entries);
                    } catch (Exception e) {
                        contentPanel.add(styledLabel("Could not load leaderboard.", AppFonts.body(), AppColors.TEXT_SECONDARY));
                        contentPanel.revalidate();
                    }
                }
            };
            worker.execute();
        }
    }

    private void renderEntries(List<LeaderboardEntry> entries) {
        contentPanel.removeAll();

        if (entries.isEmpty()) {
            JLabel empty = styledLabel("No records yet. Complete a level to appear here!", AppFonts.body(), AppColors.TEXT_SECONDARY);
            empty.setAlignmentX(CENTER_ALIGNMENT);
            contentPanel.add(Box.createVerticalGlue());
            contentPanel.add(empty);
            contentPanel.add(Box.createVerticalGlue());
            contentPanel.revalidate();
            contentPanel.repaint();
            return;
        }

        // Top 3 podium
        JPanel podium = buildPodium(entries);
        podium.setAlignmentX(CENTER_ALIGNMENT);
        contentPanel.add(podium);
        contentPanel.add(Box.createRigidArea(new Dimension(0, 14)));

        // Ranked rows
        for (int i = 0; i < entries.size(); i++) {
            contentPanel.add(buildEntryRow(entries.get(i), i + 1));
            contentPanel.add(Box.createRigidArea(new Dimension(0, 4)));
        }

        // Add vertical glue to push all elements upwards and avoid empty vertical gaps stretching
        contentPanel.add(Box.createVerticalGlue());

        contentPanel.revalidate();
        contentPanel.repaint();
    }

    private JPanel buildPodium(List<LeaderboardEntry> entries) {
        JPanel podium = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        podium.setOpaque(false);

        int[] podiumOrder = {1, 0, 2}; // 2nd, 1st, 3rd
        int[] heights = { 100, 120, 85 };

        for (int pi = 0; pi < Math.min(3, entries.size()); pi++) {
            int idx = pi < podiumOrder.length ? podiumOrder[pi] : pi;
            if (idx >= entries.size()) continue;
            LeaderboardEntry entry = entries.get(idx);

            JPanel block = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    Color col = idx == 0 ? new Color(0xFFD700) : idx == 1 ? new Color(0xC0C0C0) : new Color(0xCD7F32);
                    g2.setColor(AppColors.withAlpha(col, 60));
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                    g2.setColor(col);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 12, 12));
                    g2.dispose();
                }
            };
            block.setOpaque(false);
            block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
            block.setBorder(new EmptyBorder(8, 12, 8, 12));
            block.setPreferredSize(new Dimension(140, heights[pi]));

            final int rankIndex = idx;
            JPanel medalIcon = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    Color col = rankIndex == 0 ? new Color(0xFFD700) : rankIndex == 1 ? new Color(0xC0C0C0) : new Color(0xCD7F32);
                    GameIconRenderer.IconType it = rankIndex == 0 ? GameIconRenderer.IconType.TROPHY : GameIconRenderer.IconType.MEDAL;
                    GameIconRenderer.drawIcon(g2, it, (getWidth() - 24) / 2, 0, 24, col);
                    g2.dispose();
                }
            };
            medalIcon.setOpaque(false);
            medalIcon.setPreferredSize(new Dimension(24, 24));
            medalIcon.setMaximumSize(new Dimension(24, 24));
            medalIcon.setAlignmentX(CENTER_ALIGNMENT);
            block.add(medalIcon);

            addCentered(block, styledLabel(entry.getPlayerName(), AppFonts.bodyBold(), AppColors.TEXT_PRIMARY));
            if (entry.getCompletionTime() == -1) {
                addCentered(block, styledLabel(entry.getScore() + " pts", AppFonts.body(), AppColors.GOLD));
                addCentered(block, styledLabel("Merges: " + entry.getMoves(),
                    AppFonts.caption(), AppColors.TEXT_TERTIARY));
            } else {
                addCentered(block, styledLabel(entry.getFormattedTime(), AppFonts.body(), AppColors.GOLD));
                addCentered(block, styledLabel("S" + entry.getStageNum() + "-L" + entry.getLevelNum(),
                    AppFonts.caption(), AppColors.TEXT_TERTIARY));
            }

            podium.add(block);
        }
        podium.setMaximumSize(new Dimension(500, 130)); // Prevent podium panel from expanding vertically in BoxLayout
        return podium;
    }

    private JPanel buildEntryRow(LeaderboardEntry entry, int rank) {
        boolean isCurrentPlayer = MainFrame.getInstance().getCurrentPlayer() != null &&
            MainFrame.getInstance().getCurrentPlayer().getId() == entry.getPlayerId();

        JPanel row = new JPanel(new BorderLayout(8, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isCurrentPlayer ? AppColors.withAlpha(AppColors.GOLD, 40) : AppColors.SURFACE_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
                if (isCurrentPlayer) {
                    g2.setColor(AppColors.GOLD);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 8, 8));
                }
                g2.dispose();
            }
        };
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(8, 16, 8, 16));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        // Rank
        JLabel rankLabel = styledLabel("#" + rank, AppFonts.bodyBold(),
            rank <= 3 ? AppColors.GOLD : AppColors.TEXT_TERTIARY);
        rankLabel.setPreferredSize(new Dimension(40, 28));
        row.add(rankLabel, BorderLayout.WEST);

        // Center: name + level
        JPanel center = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        center.setOpaque(false);
        center.add(styledLabel(entry.getPlayerName(), AppFonts.bodyBold(), AppColors.TEXT_PRIMARY));
        if (entry.getCompletionTime() == -1) {
            center.add(styledLabel("Total Merges: " + entry.getMoves(),
                AppFonts.caption(), AppColors.TEXT_TERTIARY));
        } else {
            center.add(styledLabel("S" + entry.getStageNum() + "-L" + entry.getLevelNum(),
                AppFonts.caption(), AppColors.TEXT_TERTIARY));
        }
        row.add(center, BorderLayout.CENTER);

        // Right: time + stars + score
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        
        com.mergemanor.ui.components.VectorIconLabel starsLabel = new com.mergemanor.ui.components.VectorIconLabel(
            String.valueOf(entry.getStars()), GameIconRenderer.IconType.STAR, AppColors.GOLD);
        starsLabel.setFont(AppFonts.caption());
        right.add(starsLabel);

        if (entry.getCompletionTime() != -1) {
            com.mergemanor.ui.components.VectorIconLabel timeLabel = new com.mergemanor.ui.components.VectorIconLabel(
                entry.getFormattedTime(), GameIconRenderer.IconType.TIMER, AppColors.TEXT_PRIMARY);
            timeLabel.setFont(AppFonts.bodyBold());
            right.add(timeLabel);

            right.add(styledLabel("Score: " + entry.getScore(), AppFonts.body(), AppColors.TEXT_SECONDARY));
        } else {
            right.add(styledLabel("Total Points: " + entry.getScore(), AppFonts.bodyBold(), AppColors.GOLD));
        }
        row.add(right, BorderLayout.EAST);

        return row;
    }

    private void addCentered(JPanel p, JLabel l) {
        l.setAlignmentX(CENTER_ALIGNMENT);
        l.setHorizontalAlignment(SwingConstants.CENTER);
        p.add(l);
    }
}
