package com.mergemanor.ui.screens;

import com.mergemanor.assets.AssetManager;
import com.mergemanor.db.LevelProgressDAO;
import com.mergemanor.engine.*;
import com.mergemanor.exception.InvalidMergeException;
import com.mergemanor.model.*;
import com.mergemanor.ui.MainFrame;
import com.mergemanor.ui.ScreenManager;
import com.mergemanor.ui.components.ManorButton;
import com.mergemanor.ui.components.NotificationToast;
import com.mergemanor.ui.components.VectorIconLabel;
import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;
import com.mergemanor.util.GameIconRenderer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/**
 * The main gameplay screen.
 *
 * Layout:
 *   TOP:    HUD (level info, player, timer, score, moves, combo)
 *   LEFT:   Goal panel
 *   CENTER: 7×7 Merge board
 *   RIGHT:  Item family legend + stage info
 *   BOTTOM: Action bar (Undo, Hint)
 *
 * Critical Bug Fixes enforced:
 *   Bug 1: Goal completion only triggers when ALL sub-goals satisfied
 *   Bug 2: Dropping on empty cell = no-op (item stays in source)
 *   Bug 3: Countdown timer; level fails immediately at 00:00
 *   Bug 4: No auto-highlight of merge targets; only Hint reveals a pair
 */
public class GameplayScreen extends BaseScreen implements ScreenManager.Refreshable {

    // ─── Engine references ────────────────────────────────────────────────────
    private Board        board;
    private MergeEngine  mergeEngine;
    private GoalTracker  goalTracker;
    private ScoreEngine  scoreEngine;
    private HintEngine   hintEngine;
    private BoardManager boardManager;
    private LevelConfig  currentConfig;

    // ─── Timer (Bug 3 fix: countdown only) ───────────────────────────────────
    private javax.swing.Timer countdownTimer;
    private int remainingSeconds;
    private boolean timerRunning = false;
    private boolean levelActive  = false;
    private boolean isFreshLoad  = true;
    private int     undosUsed    = 0;
    private boolean animationsEnabled = true;

    // ─── Hint state ───────────────────────────────────────────────────────────
    private HintEngine.HintResult currentHint = null;
    private javax.swing.Timer hintClearTimer;
    private int hintsUsed = 0;

    // ─── Drag state ───────────────────────────────────────────────────────────
    private int dragSourceRow = -1, dragSourceCol = -1;
    private int dragX = -1, dragY = -1;
    private boolean isDragging = false;

    // ─── Score animation ─────────────────────────────────────────────────────
    private List<ScorePopup> scorePopups = new ArrayList<>();
    private javax.swing.Timer popupTimer;

    // ─── UI References ────────────────────────────────────────────────────────
    private BoardPanel   boardPanel;
    private JLabel                                      timerLabel;
    private com.mergemanor.ui.components.VectorIconLabel scoreLabel;
    private com.mergemanor.ui.components.VectorIconLabel movesLabel;
    private com.mergemanor.ui.components.VectorIconLabel comboLabel;
    private JLabel                                      levelLabel;
    private GoalDisplayPanel goalPanel;
    private ManorButton  undoBtn;
    private ManorButton  hintBtn;
    private ManorButton  pauseBtn;
    private ManorButton  settingsBtn;

    public GameplayScreen() {
        buildUI();
        loadLevel();
    }

    // --- Build UI ---

    private void buildUI() {
        setLayout(new BorderLayout(0, 0));

        add(buildHUD(), BorderLayout.NORTH);
        add(buildGoalPanel(), BorderLayout.WEST);
        add(buildBoardArea(), BorderLayout.CENTER);
        JPanel sidePanel = buildSidePanel();
        JScrollPane scroll = new JScrollPane(sidePanel);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        add(scroll, BorderLayout.EAST);
        add(buildActionBar(), BorderLayout.SOUTH);
    }

    // -- HUD --
    private JPanel buildHUD() {

        JPanel hud = new JPanel(new BorderLayout(0, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Figma HUD: near-black chocolate bar with gold separator
                g2.setColor(AppColors.FIGMA_BG_EDGE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 100));
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
                g2.dispose();
            }
        };
        hud.setOpaque(false);
        hud.setBorder(new EmptyBorder(6, 14, 6, 14));
        hud.setPreferredSize(new Dimension(1440, 52));

        // ── Left: Back button + level title ─────────────────────────────────
        JPanel leftHUD = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftHUD.setOpaque(false);

        ManorButton backBtn = new ManorButton("← BACK", ManorButton.Style.GHOST);
        backBtn.setPreferredSize(new Dimension(90, 34));
        backBtn.addActionListener(e -> exitToLevelSelect());
        leftHUD.add(backBtn);

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        // Stage name small
        JLabel stageSmall = styledLabel("STAGE 1 - LEVEL 1", AppFonts.caption(), AppColors.withAlpha(AppColors.TEXT_TERTIARY, 200));
        stageSmall.setName("hudStageName");
        // Level title
        levelLabel = styledLabel("Double Task", AppFonts.bodyBold(), AppColors.PARCHMENT);
        titleStack.add(stageSmall);
        titleStack.add(levelLabel);
        leftHUD.add(titleStack);

        hud.add(leftHUD, BorderLayout.WEST);

        // ── Center: Timer with teal border pill ──────────────────────────────
        JPanel centerHUD = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        centerHUD.setOpaque(false);

        timerLabel = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                
                Color timerColor = (remainingSeconds <= 10 && remainingSeconds > 0)
                    ? AppColors.ERROR : (remainingSeconds <= 30 && remainingSeconds > 0)
                    ? AppColors.WARNING : AppColors.TEAL_HINT;
                
                g2.setColor(AppColors.withAlpha(timerColor, 30));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.setColor(timerColor);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                
                int iconSz = 16;
                int ix = 12;
                int iy = (getHeight() - iconSz) / 2;
                GameIconRenderer.drawIcon(g2, GameIconRenderer.IconType.TIMER, ix, iy, iconSz, timerColor);
                
                g2.setFont(getFont());
                g2.setColor(timerColor);
                FontMetrics fm = g2.getFontMetrics();
                String text = getText();
                g2.drawString(text, ix + iconSz + 6, (getHeight() + fm.getAscent() - fm.getDescent()) / 2 - 1);
                
                g2.dispose();
            }
            
            @Override
            public Dimension getPreferredSize() {
                FontMetrics fm = getFontMetrics(getFont());
                int textW = fm.stringWidth(getText());
                return new Dimension(12 + 16 + 6 + textW + 12, 32);
            }
        };
        timerLabel.setFont(AppFonts.timer());
        timerLabel.setOpaque(false);
        centerHUD.add(timerLabel);
        hud.add(centerHUD, BorderLayout.CENTER);

        // ── Right: Stars + Moves + Player chip + Pause ───────────────────────
        JPanel rightHUD = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightHUD.setOpaque(false);

        // Star count
        scoreLabel = new com.mergemanor.ui.components.VectorIconLabel("0", GameIconRenderer.IconType.STAR, AppColors.GOLD_LIGHT);
        scoreLabel.setFont(AppFonts.hud());
        scoreLabel.setForeground(AppColors.GOLD_LIGHT);
        rightHUD.add(scoreLabel);

        // Moves count
        movesLabel = new com.mergemanor.ui.components.VectorIconLabel("0", GameIconRenderer.IconType.MOVES, AppColors.TEXT_SECONDARY);
        movesLabel.setFont(AppFonts.hud());
        movesLabel.setForeground(AppColors.TEXT_SECONDARY);
        rightHUD.add(movesLabel);

        // Combo (hidden by default, shown when >= 2)
        comboLabel = new com.mergemanor.ui.components.VectorIconLabel("", GameIconRenderer.IconType.NONE, AppColors.WARNING);
        comboLabel.setFont(AppFonts.hud());
        comboLabel.setForeground(AppColors.WARNING);
        comboLabel.setVisible(false);
        rightHUD.add(comboLabel);

        // Player name chip
        JPanel playerChip = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 180));
                g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                g2.dispose();
            }
        };
        playerChip.setOpaque(false);
        Player p = MainFrame.getInstance().getCurrentPlayer();
        String pName = (p != null) ? p.getName() : "Player";
        JLabel chipName = styledLabel(pName, AppFonts.bodySmall(), AppColors.PARCHMENT);
        // Gold coin dot
        JLabel coinDot = new JLabel("🟡") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.GOLD);
                g2.fillOval(2, 2, getWidth() - 4, getHeight() - 4);
                g2.dispose();
            }
        };
        coinDot.setPreferredSize(new Dimension(16, 16));
        playerChip.setBorder(new EmptyBorder(2, 8, 2, 8));
        playerChip.add(coinDot);
        playerChip.add(chipName);
        playerChip.setPreferredSize(new Dimension(Math.max(100, chipName.getPreferredSize().width + 42), 30));
        playerChip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        playerChip.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (levelActive) {
                    timerRunning = false;
                    boardPanel.setInteractionEnabled(false);
                    saveActiveLevelState();
                    ScreenManager.getInstance().navigate(ScreenManager.Screen.PROFILE);
                }
            }
        });
        rightHUD.add(playerChip);

        // Pause button
        pauseBtn = new ManorButton("⏸", "Pause", ManorButton.Style.ICON);
        pauseBtn.setPreferredSize(new Dimension(34, 34));
        pauseBtn.addActionListener(e -> pauseGame());
        rightHUD.add(pauseBtn);

        // Settings button
        settingsBtn = new ManorButton("⚙", "Settings", ManorButton.Style.ICON);
        settingsBtn.setPreferredSize(new Dimension(34, 34));
        settingsBtn.addActionListener(e -> openSettingsPage());
        rightHUD.add(settingsBtn);

        hud.add(rightHUD, BorderLayout.EAST);
        return hud;
    }



    // ── Goal panel ────────────────────────────────────────────────────────────
    private GoalDisplayPanel buildGoalPanel() {
        goalPanel = new GoalDisplayPanel();
        goalPanel.setPreferredSize(new Dimension(180, 600));
        return goalPanel;
    }

    // ── Board area ────────────────────────────────────────────────────────────
    private JPanel buildBoardArea() {
        JPanel container = new JPanel(new GridBagLayout());
        container.setOpaque(false);

        boardPanel = new BoardPanel();
        container.add(boardPanel);
        return container;
    }

    // ── Side panel ────────────────────────────────────────────────────────────
    private JPanel buildSidePanel() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(AppColors.withAlpha(AppColors.SURFACE, 220));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 60));
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(0, 0, 0, getHeight());
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(14, 10, 14, 10));
        panel.setPreferredSize(new Dimension(190, 600));
        panel.setName("sidePanel");
        return panel;
    }

    // ── Action bar ────────────────────────────────────────────────────────────
    private JPanel buildActionBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 8)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(AppColors.FIGMA_BG_EDGE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 80));
                g2.setStroke(new BasicStroke(1f));
                g2.drawLine(0, 0, getWidth(), 0);
                g2.dispose();
            }
        };
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(1440, 56));

        // Undo button
        undoBtn = new ManorButton("↩ Undo", ManorButton.Style.SECONDARY);
        undoBtn.setPreferredSize(new Dimension(110, 38));
        undoBtn.setToolTipText("Undo last merge");
        undoBtn.addActionListener(e -> undoAction());
        bar.add(undoBtn);

        // Hint button with count badge (Bug 4 fix: only reveals hint when explicitly pressed)
        hintBtn = new ManorButton("💡 Hint  3", ManorButton.Style.SECONDARY);
        hintBtn.setPreferredSize(new Dimension(118, 38));
        hintBtn.setToolTipText("Reveal a valid merge pair");
        hintBtn.addActionListener(e -> showHint());
        bar.add(hintBtn);

        // Add Items button
        ManorButton addItemsBtn = new ManorButton("✦ Add Items", ManorButton.Style.SECONDARY);
        addItemsBtn.setPreferredSize(new Dimension(130, 38));
        addItemsBtn.addActionListener(e -> {
            if (!levelActive) return;
            boolean success = boardManager.spawnItems(currentConfig);
            if (success) {
                com.mergemanor.util.SoundManager.getInstance().playMerge();
                updateHUDStats();
                boardPanel.refresh();
                undoBtn.setEnabled(boardManager.canUndo());
                autosaveBoardState();
                NotificationToast.showInfo(MainFrame.getInstance(), "Spawned new items! (+1 Move)");
            } else {
                com.mergemanor.util.SoundManager.getInstance().playInvalid();
                NotificationToast.showWarning(MainFrame.getInstance(), "Board is full! Clear space first.");
            }
        });
        bar.add(addItemsBtn);

        return bar;
    }

    // ─── Level loading ────────────────────────────────────────────────────────

    private void loadLevel() {
        loadLevel(false);
    }

    private void loadLevel(boolean forceFresh) {
        ScreenManager sm = ScreenManager.getInstance();
        currentConfig = sm.getConfigurator().getLevel(sm.getSelectedStage(), sm.getSelectedLevel());
        if (currentConfig == null) return;

        stageTheme = sm.getSelectedStage();

        // Initialize engines
        board        = new Board();
        mergeEngine  = new MergeEngine();
        goalTracker  = new GoalTracker(currentConfig.getGoal());
        scoreEngine  = new ScoreEngine();
        hintEngine   = new HintEngine(mergeEngine);
        boardManager = new BoardManager(board, mergeEngine, goalTracker, scoreEngine);

        // Check for saved board state (resume support)
        Player player = MainFrame.getInstance().getCurrentPlayer();
        com.mergemanor.db.LevelProgressDAO.SavedBoardState savedState = null;
        if (!forceFresh && player != null && player.getId() > 0) {
            savedState = sm.getProgressDAO().loadBoardState(player.getId());
        }

        if (savedState != null && savedState.stageNum == sm.getSelectedStage() && savedState.levelNum == sm.getSelectedLevel()) {
            restoreSavedState(savedState);
        } else {
            boardManager.initializeBoard(currentConfig);
            remainingSeconds = currentConfig.getTimeLimitSeconds();
            // If starting fresh or another level was saved, clear that other saved state
            if (player != null && player.getId() > 0) {
                sm.clearBoardStateAsync(player.getId());
            }
        }

        // Re-enable interactions and reset drag states
        boardPanel.setInteractionEnabled(true);
        dragSourceRow = -1;
        dragSourceCol = -1;
        dragX = -1;
        dragY = -1;
        isDragging = false;

        // Update HUD
        levelLabel.setText("Stage " + currentConfig.getStageNum() + " — Level " + currentConfig.getLevelNum());
        updateTimerDisplay();
        updateHUDStats();

        // Update goal panel
        goalPanel.setGoal(goalTracker.getCurrentGoal());

        // Update side panel
        updateSidePanel();

        // Reset hint state
        currentHint = null;
        hintsUsed   = 0;
        undosUsed   = 0;

        // Reset undo button state
        undoBtn.setEnabled(boardManager.canUndo());

        // Start level
        levelActive = true;
        startTimer();

        // Refresh board visuals
        boardPanel.refresh();
    }

    private void restoreSavedState(com.mergemanor.db.LevelProgressDAO.SavedBoardState savedState) {
        String[][] grid = new com.google.gson.Gson().fromJson(savedState.boardJson, String[][].class);
        board.fromIdGrid(grid, com.mergemanor.model.ItemRegistry.getInstance());
        scoreEngine.restoreState(savedState.score, savedState.combo);
        scoreEngine.setMoveCount(savedState.moves);
        remainingSeconds = savedState.remainingTime;
        goalTracker.restoreGoalProgress(savedState.goalProgressJson);
        goalTracker.updateGoalProgressFromBoard(board);
    }

    public void saveActiveLevelState() {
        autosaveBoardState();
    }

    private void autosaveBoardState() {
        Player player = MainFrame.getInstance().getCurrentPlayer();
        if (player == null || player.getId() <= 0 || !levelActive) return;

        int stageNum = currentConfig.getStageNum();
        int levelNum = currentConfig.getLevelNum();
        int score = scoreEngine.getCurrentScore();
        int moves = scoreEngine.getMoveCount();
        int remaining = remainingSeconds;
        int combo = scoreEngine.getCombo();

        ScreenManager.getInstance().saveBoardStateAsync(
            player.getId(), stageNum, levelNum, board, score, moves, remaining,
            goalTracker.getCurrentGoal(), combo
        );
    }

    private void updateSidePanel() {
        // Find the east component (sidePanel)
        Component eastComp = ((BorderLayout) getLayout()).getLayoutComponent(BorderLayout.EAST);
        JPanel sidePanel = null;
        if (eastComp instanceof JScrollPane scroll) {
            sidePanel = (JPanel) scroll.getViewport().getView();
        } else if (eastComp instanceof JPanel panel) {
            sidePanel = panel;
        }
        if (sidePanel == null) return;

        sidePanel.removeAll();
        sidePanel.setLayout(new BoxLayout(sidePanel, BoxLayout.Y_AXIS));
        sidePanel.setBorder(new EmptyBorder(14, 10, 14, 10));
        int panW = 170;

        // ── CELL STATES section ───────────────────────────────────────────────
        JLabel statesTitle = styledLabel("CELL STATES", AppFonts.caption(), AppColors.withAlpha(AppColors.TEXT_TERTIARY, 200));
        statesTitle.setAlignmentX(LEFT_ALIGNMENT);
        sidePanel.add(statesTitle);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 8)));

        // Cell state legend rows
        String[][] cellStates = {
            {"Empty",    "#251206", "#4A2510"},
            {"Has Item", "#3A1C09", "#4A2510"},
            {"Selected", "#E8B84B", "#C8921A"},
            {"Hint",     "#0D3D2A", "#34D399"},
            {"Locked",   "#180800", "#2A1200"},
        };
        for (String[] state : cellStates) {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(panW, 24));
            row.setAlignmentX(LEFT_ALIGNMENT);

            // Color chip
            Color bgC = Color.decode(state[1]);
            Color bdC = Color.decode(state[2]);
            JLabel chip = new JLabel() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(bgC);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 5, 5);
                    g2.setColor(bdC);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 5, 5);
                    g2.dispose();
                }
            };
            chip.setPreferredSize(new Dimension(18, 14));
            chip.setOpaque(false);
            row.add(chip);
            row.add(styledLabel(state[0], AppFonts.caption(), AppColors.TEXT_SECONDARY));
            sidePanel.add(row);
        }

        // Hint tip card
        sidePanel.add(Box.createRigidArea(new Dimension(0, 6)));
        JPanel tipCard = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.withAlpha(AppColors.EMERALD_DARK, 160));
                g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
                g2.dispose();
            }
        };
        tipCard.setOpaque(false);
        tipCard.setLayout(new FlowLayout(FlowLayout.LEFT, 4, 4));
        tipCard.setMaximumSize(new Dimension(panW, 38));
        tipCard.setAlignmentX(LEFT_ALIGNMENT);
        VectorIconLabel tipIcon = new VectorIconLabel("", GameIconRenderer.IconType.HINT, AppColors.TEAL_HINT);
        tipIcon.setIconSize(14);
        JLabel tipText = styledLabel("Use Hint to reveal a\nmerge pair", AppFonts.caption(), AppColors.EMERALD_LIGHT);
        tipCard.add(tipIcon);
        tipCard.add(tipText);
        sidePanel.add(tipCard);

        sidePanel.add(Box.createRigidArea(new Dimension(0, 14)));

        // ── Stage info card ───────────────────────────────────────────────────
        com.mergemanor.model.StageConfig stg = ScreenManager.getInstance().getConfigurator()
            .getStage(currentConfig.getStageNum());
        String stageName = stg != null ? stg.getStageName() : "Stage " + currentConfig.getStageNum();
        String stageTagline = stg != null ? stg.getThemeDescription() : "";

        JPanel stageCard = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 220));
                g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.setColor(AppColors.withAlpha(AppColors.SEPARATOR, 150));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth()-1, getHeight()-1, 12, 12));
                g2.dispose();
            }
        };
        stageCard.setOpaque(false);
        stageCard.setLayout(new BoxLayout(stageCard, BoxLayout.Y_AXIS));
        stageCard.setBorder(new EmptyBorder(10, 10, 10, 10));
        stageCard.setMaximumSize(new Dimension(panW, 90));
        stageCard.setAlignmentX(LEFT_ALIGNMENT);

        // Stage icon (castle)
        JPanel stageIconPanel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int sz = Math.min(getWidth(), getHeight()) - 2;
                g2.setColor(AppColors.withAlpha(AppColors.CHOCOLATE_DARK, 200));
                g2.fillOval(0, 0, sz, sz);
                g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 120));
                g2.setStroke(new BasicStroke(1f));
                g2.drawOval(0, 0, sz, sz);
                GameIconRenderer.drawIcon(g2, GameIconRenderer.IconType.HOME, 4, 4, sz - 8, AppColors.GOLD);
                g2.dispose();
            }
        };
        stageIconPanel.setPreferredSize(new Dimension(36, 36));
        stageIconPanel.setMaximumSize(new Dimension(36, 36));
        stageIconPanel.setOpaque(false);
        stageIconPanel.setAlignmentX(CENTER_ALIGNMENT);
        stageCard.add(stageIconPanel);
        stageCard.add(Box.createRigidArea(new Dimension(0, 5)));

        JLabel stageNameLbl = styledLabel(stageName, AppFonts.bodyBold(), AppColors.PARCHMENT);
        stageNameLbl.setAlignmentX(CENTER_ALIGNMENT);
        stageCard.add(stageNameLbl);

        if (!stageTagline.isEmpty()) {
            JLabel tagline = styledLabel(stageTagline, AppFonts.caption(), AppColors.TEXT_TERTIARY);
            tagline.setAlignmentX(CENTER_ALIGNMENT);
            stageCard.add(tagline);
        }

        sidePanel.add(stageCard);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 14)));

        // ── MERGE CHAIN section ───────────────────────────────────────────────
        JLabel chainTitle = styledLabel("MERGE CHAINS", AppFonts.caption(), AppColors.withAlpha(AppColors.TEXT_TERTIARY, 200));
        chainTitle.setAlignmentX(LEFT_ALIGNMENT);
        sidePanel.add(chainTitle);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 8)));

        ItemRegistry reg = ItemRegistry.getInstance();
        
        // 1. Gather all families involved in this level config
        Set<ItemFamily> levelFamilies = new LinkedHashSet<>();
        // Stage primary first
        if (stg != null) {
            levelFamilies.add(stg.getPrimaryFamily());
        }
        for (String id : currentConfig.getStartingItemIds()) {
            Item item = reg.getById(id);
            if (item != null) levelFamilies.add(item.getFamily());
        }
        for (SubGoal subGoal : goalTracker.getCurrentGoal().getSubGoals()) {
            levelFamilies.add(subGoal.getTargetItem().getFamily());
        }

        for (ItemFamily family : levelFamilies) {
            List<Item> items = reg.getFamily(family);
            if (items == null || items.isEmpty()) continue;

            // Header for this family
            JLabel famLbl = styledLabel(family.getDisplayName() + " Family", AppFonts.caption().deriveFont(Font.BOLD), AppColors.GOLD_LIGHT);
            famLbl.setAlignmentX(LEFT_ALIGNMENT);
            sidePanel.add(famLbl);
            sidePanel.add(Box.createRigidArea(new Dimension(0, 4)));

            // Find which item is currently the "active" tier on the board for this family
            int activeTier = 1;
            if (board != null) {
                for (int r = 0; r < Board.ROWS; r++) {
                    for (int c = 0; c < Board.COLS; c++) {
                        Item it = board.getItem(r, c);
                        if (it != null && it.getFamily() == family) {
                            activeTier = Math.max(activeTier, it.getTier());
                        }
                    }
                }
            }
            final int activeT = activeTier;

            for (Item item : items) {
                boolean isActive = item.getTier() == activeT;
                boolean isMerged = item.getTier() < activeT;

                JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
                row.setOpaque(false);
                row.setMaximumSize(new Dimension(panW, 30));
                row.setAlignmentX(LEFT_ALIGNMENT);

                // Active row indicator
                if (isActive) {
                    JPanel activeRow = new JPanel() {
                        @Override protected void paintComponent(Graphics g) {
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 200));
                            g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 8, 8));
                            g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 120));
                            g2.setStroke(new BasicStroke(1f));
                            g2.draw(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth()-1, getHeight()-1, 8, 8));
                            g2.dispose();
                        }
                    };
                    activeRow.setOpaque(false);
                    activeRow.setLayout(new FlowLayout(FlowLayout.LEFT, 6, 2));
                    activeRow.setMaximumSize(new Dimension(panW - 6, 30));
                    activeRow.setAlignmentX(LEFT_ALIGNMENT);

                    // Small icon
                    JLabel iconLbl = new JLabel() {
                        @Override protected void paintComponent(Graphics g) {
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.drawImage(AssetManager.getItemIcon(item, 18), 0, 0, null);
                            g2.dispose();
                        }
                    };
                    iconLbl.setPreferredSize(new Dimension(18, 18));

                    activeRow.add(iconLbl);
                    activeRow.add(styledLabel(item.getName(), AppFonts.bodyBold(), AppColors.PARCHMENT));
                    // Arrow indicating next merge target
                    activeRow.add(styledLabel("◀", AppFonts.caption(), AppColors.GOLD));
                    row.add(activeRow);
                } else {
                    // Small icon
                    JLabel iconLbl = new JLabel() {
                        @Override protected void paintComponent(Graphics g) {
                            Graphics2D g2 = (Graphics2D) g.create();
                            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, isMerged ? 0.45f : 0.85f));
                            g2.drawImage(AssetManager.getItemIcon(item, 16), 0, 0, null);
                            g2.dispose();
                        }
                    };
                    iconLbl.setPreferredSize(new Dimension(16, 16));
                    row.add(iconLbl);
                    row.add(styledLabel(item.getName(), AppFonts.caption(),
                        isMerged ? AppColors.TEXT_TERTIARY : AppColors.TEXT_SECONDARY));
                }
                sidePanel.add(row);
            }
            sidePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }

        sidePanel.add(Box.createVerticalGlue());
        sidePanel.revalidate();
        sidePanel.repaint();
    }

    // ─── Timer (Bug 3 fix) ────────────────────────────────────────────────────

    private void startTimer() {
        stopTimer(); // Bug 3 fix: always stop any existing timer before starting new one

        countdownTimer = new javax.swing.Timer(1000, e -> {
            if (!levelActive || !timerRunning) return;

            remainingSeconds--;
            updateTimerDisplay();

            if (remainingSeconds <= 30) {
                timerLabel.setForeground(remainingSeconds <= 10 ? AppColors.ERROR : AppColors.WARNING);
                timerLabel.repaint();
            }

            // Bug 3 fix: immediately fail at exactly 00:00
            if (remainingSeconds <= 0) {
                remainingSeconds = 0;
                updateTimerDisplay();
                stopTimer();
                onTimeUp();
            }
        });
        timerRunning = true;
        countdownTimer.start();
    }

    /** Safely stops the countdown timer. Bug 3 fix: prevents duplicate timers. */
    private void stopTimer() {
        if (countdownTimer != null) {
            countdownTimer.stop();
            countdownTimer = null;
        }
        timerRunning = false;
    }

    private void updateTimerDisplay() {
        int m = remainingSeconds / 60;
        int s = remainingSeconds % 60;
        timerLabel.setText(String.format("%02d:%02d", m, s));
    }

    /** Bug 3 fix: called exactly when timer reaches 00:00. */
    private void onTimeUp() {
        levelActive = false;
        boardPanel.setInteractionEnabled(false);
        com.mergemanor.util.SoundManager.getInstance().playInvalid();

        SwingUtilities.invokeLater(() -> {
            showLevelFailed("Time's Up!");
        });
    }

    // ─── Pause / Resume ──────────────────────────────────────────────────────

    private void pauseGame() {
        if (!levelActive) return;
        timerRunning = false;
        boardPanel.setInteractionEnabled(false);
        showPauseDialog();
    }

    private void resumeGame() {
        if (!levelActive) return;
        boardPanel.setInteractionEnabled(true);
        timerRunning = true;
    }

    private void showPauseDialog() {
        JDialog dialog = new JDialog(MainFrame.getInstance(), "Game Paused", true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        JPanel content = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Drop shadow
                g2.setColor(new Color(0, 0, 0, 80));
                g2.fill(new RoundRectangle2D.Float(4, 6, getWidth() - 4, getHeight() - 4, 22, 22));
                // Card background
                GradientPaint gp = new GradientPaint(0, 0, AppColors.CHOCOLATE_BROWN, 0, getHeight(), AppColors.CHOCOLATE_DARK);
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 4, getHeight() - 4, 22, 22));
                g2.setColor(AppColors.GOLD_BORDER);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 5, getHeight() - 5, 22, 22));
                g2.dispose();
            }
        };
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(30, 40, 30, 40));
        content.setPreferredSize(new Dimension(330, 340));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.insets = new Insets(8, 0, 8, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridy = 0;
        JLabel pauseTitle = styledLabel("PAUSED", AppFonts.displaySmall(), AppColors.GOLD);
        pauseTitle.setHorizontalAlignment(SwingConstants.CENTER);
        content.add(pauseTitle, gbc);

        gbc.gridy = 1;
        int m = remainingSeconds / 60, s = remainingSeconds % 60;
        JLabel timeLeft = styledLabel("Time remaining: " + String.format("%02d:%02d", m, s),
            AppFonts.body(), AppColors.PARCHMENT);
        timeLeft.setHorizontalAlignment(SwingConstants.CENTER);
        content.add(timeLeft, gbc);

        gbc.gridy = 2;
        ManorButton resumeBtn = new ManorButton("Resume", ManorButton.Style.PRIMARY);
        resumeBtn.addActionListener(e -> { dialog.dispose(); resumeGame(); });
        content.add(resumeBtn, gbc);

        gbc.gridy = 3;
        ManorButton restartBtn = new ManorButton("Restart Level", ManorButton.Style.SECONDARY);
        restartBtn.addActionListener(e -> { dialog.dispose(); restartLevel(); });
        content.add(restartBtn, gbc);

        gbc.gridy = 4;
        ManorButton saveExitBtn = new ManorButton("Save & Exit", ManorButton.Style.SECONDARY);
        saveExitBtn.addActionListener(e -> { dialog.dispose(); saveAndExit(); });
        content.add(saveExitBtn, gbc);

        gbc.gridy = 5;
        ManorButton menuBtn = new ManorButton("Main Menu", ManorButton.Style.GHOST);
        menuBtn.addActionListener(e -> { dialog.dispose(); exitToMenu(); });
        content.add(menuBtn, gbc);

        dialog.add(content);
        dialog.pack();
        dialog.setLocationRelativeTo(MainFrame.getInstance());
        dialog.setVisible(true);
    }

    private void openSettingsPage() {
        if (!levelActive) return;
        timerRunning = false;
        boardPanel.setInteractionEnabled(false);
        saveActiveLevelState();
        ScreenManager.getInstance().navigate(ScreenManager.Screen.SETTINGS);
    }

    @Override
    public void onShow() {
        if (isFreshLoad) {
            isFreshLoad = false;
            return;
        }
        final Player p = MainFrame.getInstance().getCurrentPlayer();
        if (p != null) {
            new Thread(() -> {
                try {
                    com.mergemanor.db.SettingsDAO settingsDAO = new com.mergemanor.db.SettingsDAO();
                    boolean[] s = settingsDAO.loadSettings(p.getId());
                    animationsEnabled = s[2];
                } catch (Exception ex) {
                    animationsEnabled = true;
                }
            }, "Gameplay-Settings-Load").start();
        } else {
            animationsEnabled = true;
        }
        if (levelActive) {
            timerRunning = false;
            boardPanel.setInteractionEnabled(false);
            showPauseDialog();
        }
    }

    private void restartLevel() {
        stopTimer();
        levelActive = false;
        scorePopups.clear();
        Player player = MainFrame.getInstance().getCurrentPlayer();
        if (player != null && player.getId() > 0) {
            ScreenManager.getInstance().clearBoardStateAsync(player.getId());
        }
        loadLevel(true);
    }

    private void saveAndExit() {
        stopTimer();
        levelActive = false;

        // Save board state in background
        Player player = MainFrame.getInstance().getCurrentPlayer();
        if (player != null && player.getId() > 0) {
            SwingWorker<Void, Void> worker = new SwingWorker<>() {
                @Override
                protected Void doInBackground() {
                    new LevelProgressDAO().saveBoardState(
                        player.getId(), currentConfig.getStageNum(), currentConfig.getLevelNum(),
                        board, scoreEngine.getCurrentScore(), scoreEngine.getMoveCount(),
                        remainingSeconds, goalTracker.getCurrentGoal(), scoreEngine.getCombo());
                    return null;
                }
                @Override
                protected void done() {
                    NotificationToast.showSuccess(MainFrame.getInstance(), "Progress saved!");
                    ScreenManager.getInstance().navigate(ScreenManager.Screen.LEVEL_SELECT);
                }
            };
            worker.execute();
        } else {
            ScreenManager.getInstance().navigate(ScreenManager.Screen.LEVEL_SELECT);
        }
    }

    private void exitToLevelSelect() {
        stopTimer();
        levelActive = false;
        ScreenManager.getInstance().navigate(ScreenManager.Screen.LEVEL_SELECT);
    }

    private void exitToMenu() {
        stopTimer();
        levelActive = false;
        ScreenManager.getInstance().navigate(ScreenManager.Screen.MAIN_MENU);
    }

    // ─── Undo ─────────────────────────────────────────────────────────────────

    private void undoAction() {
        if (!levelActive) return;
        undosUsed++;
        GameState prev = boardManager.undo();
        if (prev == null) {
            NotificationToast.showInfo(MainFrame.getInstance(), "Nothing to undo.");
            return;
        }
        remainingSeconds = prev.getRemainingTime() > 0 ? prev.getRemainingTime() : remainingSeconds;
        scoreEngine.resetCombo();
        currentHint = null; // clear hint on undo
        updateHUDStats();
        goalPanel.setGoal(goalTracker.getCurrentGoal());
        boardPanel.refresh();
        undoBtn.setEnabled(boardManager.canUndo());
        autosaveBoardState();
    }

    // ─── Hint (Bug 4 fix) ────────────────────────────────────────────────────

    /**
     * Bug 4 fix: Hint is ONLY shown when player explicitly presses the Hint button.
     * Never called automatically. Never auto-highlights all matching items.
     */
    private void showHint() {
        if (!levelActive) return;

        currentHint = hintEngine.findHint(board);
        hintsUsed++;
        scoreEngine.resetCombo();
        scoreEngine.restoreState(
            Math.max(0, scoreEngine.getCurrentScore() - HintEngine.HINT_PENALTY),
            scoreEngine.getCombo());

        if (currentHint == null) {
            com.mergemanor.util.SoundManager.getInstance().playInvalid();
            NotificationToast.showWarning(MainFrame.getInstance(), "No valid merges available!");
        } else {
            com.mergemanor.util.SoundManager.getInstance().playHint();
            NotificationToast.showInfo(MainFrame.getInstance(),
                "Hint: Try merging these two items! 💡");
            // Clear hint after 3 seconds
            if (hintClearTimer != null) hintClearTimer.stop();
            hintClearTimer = new javax.swing.Timer(3000, e -> {
                currentHint = null;
                boardPanel.refresh();
                ((javax.swing.Timer) e.getSource()).stop();
            });
            hintClearTimer.setRepeats(false);
            hintClearTimer.start();
        }

        updateHUDStats();
        boardPanel.refresh();
    }

    // ─── Merge handling ──────────────────────────────────────────────────────

    /** Called by BoardPanel when a cell is clicked. */
    void onCellClicked(int row, int col) {
        if (!levelActive) return;

        BoardManager.ClickResult result = boardManager.handleCellClick(row, col);

        switch (result.action) {
            case MERGED -> {
                currentHint = null;
                onMergeSuccess(result.mergeResult);
            }
            case MERGE_FAILED -> {
                com.mergemanor.util.SoundManager.getInstance().playInvalid();
                boardPanel.flashInvalidCell(row, col);
                NotificationToast.showWarning(MainFrame.getInstance(), "Items don't match!");
            }
            case SELECTED -> {
                com.mergemanor.util.SoundManager.getInstance().playDrag();
            }
            case DESELECTED -> {
                com.mergemanor.util.SoundManager.getInstance().playDrop();
            }
            case CANCELLED_EMPTY_TARGET -> {
                com.mergemanor.util.SoundManager.getInstance().playDrop();
            }
            default -> { /* CLICKED_EMPTY — board will redraw */ }
        }

        undoBtn.setEnabled(boardManager.canUndo());
        boardPanel.refresh();
    }

    /** Called by BoardPanel after a drag-to-merge. */
    void onDragMerge(int srcRow, int srcCol, int tgtRow, int tgtCol) {
        if (!levelActive) return;

        // Bug 2 fix: board.isEmpty check is done in BoardManager.handleDragMerge
        try {
            MergeEngine.MergeResult result = boardManager.handleDragMerge(srcRow, srcCol, tgtRow, tgtCol);
            currentHint = null;
            onMergeSuccess(result);
        } catch (IllegalArgumentException e) {
            // Bug 2 fix: drop onto empty cell — silently ignore
            com.mergemanor.util.SoundManager.getInstance().playDrop();
            boardPanel.refresh();
        } catch (InvalidMergeException e) {
            com.mergemanor.util.SoundManager.getInstance().playInvalid();
            boardPanel.flashInvalidCell(tgtRow, tgtCol);
            NotificationToast.showWarning(MainFrame.getInstance(), "Items don't match!");
        }

        undoBtn.setEnabled(boardManager.canUndo());
        boardPanel.refresh();
    }

    private void onMergeSuccess(MergeEngine.MergeResult result) {
        com.mergemanor.util.SoundManager.getInstance().playMerge();
        boardPanel.triggerMergeAnimation(result.tgtRow, result.tgtCol);
        Player player = MainFrame.getInstance().getCurrentPlayer();
        if (player != null) {
            player.incrementMerges();
            com.mergemanor.engine.AchievementManager.getInstance()
                .checkMergeAchievements(player, scoreEngine.getCombo());
        }

        updateHUDStats();
        goalPanel.setGoal(goalTracker.getCurrentGoal());

        // Show score popup
        addScorePopup(result.tgtRow, result.tgtCol,
            "+" + result.resultItem.getBaseScore() * scoreEngine.getCombo());

        // Combo badge
        if (scoreEngine.getCombo() >= 2) {
            addScorePopup(result.tgtRow, result.tgtCol - 1, "×" + scoreEngine.getCombo() + " COMBO!");
        }

        // Check goal completion (Bug 1 fix: ALL sub-goals must be complete)
        if (goalTracker.isGoalComplete()) {
            SwingUtilities.invokeLater(this::onLevelComplete);
            return;
        }

        autosaveBoardState();

        // Check board-full / no valid merge (game over detection)
        if (board.isFull() && !mergeEngine.hasAnyValidMerge(board)) {
            SwingUtilities.invokeLater(() -> showLevelFailed("Board Full — No Moves Left!"));
        }
    }

    private void updateHUDStats() {
        scoreLabel.setText(String.valueOf(scoreEngine.getCurrentScore()));
        movesLabel.setText(String.valueOf(scoreEngine.getMoveCount()));

        int combo = scoreEngine.getCombo();
        if (combo >= 2) {
            comboLabel.setText("×" + combo + " COMBO!");
            comboLabel.setForeground(combo >= 3 ? AppColors.WARNING : AppColors.GOLD);
            comboLabel.setVisible(true);
        } else {
            comboLabel.setVisible(false);
        }

        // Update timer foreground color dynamically
        if (timerLabel != null) {
            Color tColor = (remainingSeconds <= 10 && remainingSeconds > 0) ? AppColors.ERROR
                         : (remainingSeconds <= 30 && remainingSeconds > 0) ? AppColors.WARNING
                         : AppColors.TEAL_HINT;
            timerLabel.setForeground(tColor);
        }

        // Update hint button badge
        if (hintBtn != null) {
            int hintsLeft = Math.max(0, 3 - hintsUsed);
            hintBtn.setText("💡 Hint  " + hintsLeft);
        }
    }


    // ─── Level complete ───────────────────────────────────────────────────────

    private void onLevelComplete() {
        stopTimer();
        levelActive = false;
        boardPanel.setInteractionEnabled(false);
        com.mergemanor.util.SoundManager.getInstance().playVictory();

        int timeSpent = currentConfig.getTimeLimitSeconds() - remainingSeconds;
        int bonus = scoreEngine.addCompletionBonus(remainingSeconds,
            currentConfig.getMoveLimit(), scoreEngine.getMoveCount());
        int finalScore = scoreEngine.getCurrentScore();
        int stars = scoreEngine.calculateStars(true, remainingSeconds,
            currentConfig.getTimeBonusThreshold(), currentConfig.getMoveEfficiencyThreshold());

        // Record progress in background
        ScreenManager sm = ScreenManager.getInstance();
        final Player player = MainFrame.getInstance().getCurrentPlayer();
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                sm.recordLevelComplete(currentConfig.getStageNum(), currentConfig.getLevelNum(),
                    true, stars, finalScore, timeSpent, scoreEngine.getMoveCount(), hintsUsed, undosUsed);
                if (player != null && player.getId() > 0) {
                    sm.clearBoardStateAsync(player.getId());
                }
                sm.loadProgress();
                return null;
            }
        };
        worker.execute();

        // Show completion dialog
        SwingUtilities.invokeLater(() -> showLevelCompleteDialog(stars, finalScore, bonus, timeSpent));
    }

    private void showLevelCompleteDialog(int stars, int score, int bonus, int timeSpent) {
        JDialog dialog = new JDialog(MainFrame.getInstance(), "Level Complete!", true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        // ── Outer panel: full-screen dim overlay + centered card ─────────────
        JPanel overlay = new JPanel(new GridBagLayout());
        overlay.setBackground(AppColors.withAlpha(new Color(0, 0, 0), 160));
        overlay.setOpaque(true);

        // ── Victory card panel ────────────────────────────────────────────────
        JPanel content = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Drop shadow
                g2.setColor(new Color(0, 0, 0, 110));
                g2.fill(new RoundRectangle2D.Float(6, 8, getWidth() - 4, getHeight() - 4, 26, 26));
                // Card background: Figma warm chocolate gradient
                GradientPaint gp = new GradientPaint(0, 0, AppColors.FIGMA_BG_TOP,
                    0, getHeight(), AppColors.FIGMA_BG_EDGE);
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 5, getHeight() - 5, 26, 26));
                // Gold border
                g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 180));
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 7, getHeight() - 7, 26, 26));
                g2.dispose();
            }
        };
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(30, 30, 28, 30));
        content.setPreferredSize(new Dimension(480, 560));
        content.setMaximumSize(new Dimension(480, 560));

        // ── "Flawless Victory!" title ────────────────────────────────────────
        String titleText = stars >= 3 ? "Flawless Victory!"
                         : stars >= 2 ? "Great Job!"
                         : "Level Complete!";
        JLabel titleLbl = new JLabel(titleText);
        titleLbl.setFont(AppFonts.displayMedium().deriveFont(Font.BOLD, 26f));
        titleLbl.setForeground(AppColors.TEXT_PRIMARY);
        titleLbl.setAlignmentX(CENTER_ALIGNMENT);
        titleLbl.setHorizontalAlignment(SwingConstants.CENTER);
        content.add(titleLbl);
        content.add(Box.createRigidArea(new Dimension(0, 14)));
 
        // ── Stars row (large gold stars) ─────────────────────────────────────
        JPanel starRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int starSz = 42, gap = 12;
                int totalW = 3 * starSz + 2 * gap;
                int sx = (getWidth() - totalW) / 2;
                for (int i = 0; i < 3; i++) {
                    Color sc = i < stars ? AppColors.STAR_FILLED : AppColors.STAR_EMPTY;
                    GameIconRenderer.drawIcon(g2, GameIconRenderer.IconType.STAR,
                        sx + i * (starSz + gap), 2, starSz, sc);
                }
                g2.dispose();
            }
        };
        starRow.setOpaque(false);
        starRow.setPreferredSize(new Dimension(180, 50));
        starRow.setMaximumSize(new Dimension(Short.MAX_VALUE, 54));
        starRow.setAlignmentX(CENTER_ALIGNMENT);
        content.add(starRow);
        content.add(Box.createRigidArea(new Dimension(0, 12)));
 
        // ── Manor Entrance · Level N pill label ──────────────────────────────
        JPanel stageChip = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 3)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 200));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                g2.setColor(AppColors.withAlpha(AppColors.SEPARATOR, 160));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth()-1, getHeight()-1, getHeight(), getHeight()));
                g2.dispose();
            }
        };
        stageChip.setOpaque(false);
        stageChip.setMaximumSize(new Dimension(280, 36));
        stageChip.setAlignmentX(CENTER_ALIGNMENT);
        ScreenManager smRef = ScreenManager.getInstance();
        com.mergemanor.model.StageConfig stgCfg = smRef.getConfigurator().getStage(currentConfig.getStageNum());
        String stageName = stgCfg != null ? stgCfg.getStageName() : "Stage " + currentConfig.getStageNum();
        JLabel stageChipLbl = new JLabel(stageName + " · Level " + currentConfig.getLevelNum());
        stageChipLbl.setFont(AppFonts.bodySmall());
        stageChipLbl.setForeground(AppColors.TEXT_SECONDARY);
        stageChip.add(stageChipLbl);
        content.add(stageChip);
        content.add(Box.createRigidArea(new Dimension(0, 16)));

        // ── Stats card: Time / Score / Moves ──────────────────────────────────
        JPanel statsCard = new JPanel(new GridLayout(1, 3, 0, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 190));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setColor(AppColors.withAlpha(AppColors.SEPARATOR, 140));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth()-1, getHeight()-1, 14, 14));
                g2.dispose();
            }
        };
        statsCard.setOpaque(false);
        statsCard.setMaximumSize(new Dimension(Short.MAX_VALUE, 76));
        statsCard.setAlignmentX(CENTER_ALIGNMENT);

        int tsM = timeSpent / 60, tsS = timeSpent % 60;
        String timeStr = String.format("%d:%02d", tsM, tsS);
        String[][] statsData = {
            {"TIME", timeStr, "TIME", "Best: " + timeStr},
            {"SCORE", String.valueOf(score), "SCORE", ""},
            {"MOVES", String.valueOf(scoreEngine.getMoveCount()), "MOVES", ""},
        };
        Color[] statsColors = {AppColors.TEAL_HINT, AppColors.GOLD_LIGHT, AppColors.PARCHMENT};
        for (int i = 0; i < 3; i++) {
            JPanel col = new JPanel();
            col.setOpaque(false);
            col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
            col.setBorder(new EmptyBorder(10, 8, 6, 8));
            final int index = i;
            JPanel iconPanel = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    GameIconRenderer.IconType it = (index == 0) ? GameIconRenderer.IconType.TIMER
                                                 : (index == 1) ? GameIconRenderer.IconType.STAR
                                                 : GameIconRenderer.IconType.MOVES;
                    GameIconRenderer.drawIcon(g2, it, (getWidth() - 16) / 2, 0, 16, statsColors[index]);
                    g2.dispose();
                }
            };
            iconPanel.setOpaque(false);
            iconPanel.setPreferredSize(new Dimension(16, 16));
            iconPanel.setAlignmentX(CENTER_ALIGNMENT);
            
            JLabel val = styledLabel(statsData[i][1], AppFonts.scoreLarge().deriveFont(Font.BOLD, 22f), statsColors[i]);
            val.setAlignmentX(CENTER_ALIGNMENT);
            val.setHorizontalAlignment(SwingConstants.CENTER);
            JLabel lbl = styledLabel(statsData[i][2], AppFonts.caption(), AppColors.TEXT_TERTIARY);
            lbl.setAlignmentX(CENTER_ALIGNMENT);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            col.add(iconPanel);
            col.add(val);
            col.add(lbl);
            if (!statsData[i][3].isEmpty()) {
                JLabel best = styledLabel(statsData[i][3], AppFonts.caption(), AppColors.withAlpha(AppColors.TEXT_TERTIARY, 160));
                best.setAlignmentX(CENTER_ALIGNMENT);
                col.add(best);
            }
            statsCard.add(col);
        }
        content.add(statsCard);
        content.add(Box.createRigidArea(new Dimension(0, 14)));

        // ── Bonus breakdown card ──────────────────────────────────────────────
        JPanel bonusCard = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 190));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setColor(AppColors.withAlpha(AppColors.SEPARATOR, 140));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth()-1, getHeight()-1, 14, 14));
                g2.dispose();
            }
        };
        bonusCard.setOpaque(false);
        bonusCard.setLayout(new BoxLayout(bonusCard, BoxLayout.Y_AXIS));
        bonusCard.setBorder(new EmptyBorder(12, 16, 12, 16));
        bonusCard.setMaximumSize(new Dimension(Short.MAX_VALUE, 200));
        bonusCard.setAlignmentX(CENTER_ALIGNMENT);

        // Header
        JLabel bonusHdr = styledLabel("BONUS BREAKDOWN", AppFonts.caption(), AppColors.withAlpha(AppColors.TEXT_TERTIARY, 180));
        bonusHdr.setAlignmentX(CENTER_ALIGNMENT);
        bonusCard.add(bonusHdr);
        bonusCard.add(Box.createRigidArea(new Dimension(0, 8)));

        // Separator
        JSeparator bonusSep = separator();
        bonusSep.setMaximumSize(new Dimension(Short.MAX_VALUE, 1));
        bonusCard.add(bonusSep);
        bonusCard.add(Box.createRigidArea(new Dimension(0, 8)));

        int baseScore = Math.max(0, score - bonus);
        int starBonus = stars * 200;
        int speedBonus = remainingSeconds > 30 ? 500 : remainingSeconds > 10 ? 200 : 0;
        int effBonus   = Math.max(0, bonus - starBonus - speedBonus);
        String[][] breakdown = {
            {"Base Score",        "+" + baseScore},
            {"Star Bonus (" + stars + "★)",  "+" + starBonus},
            {"Speed Bonus",       "+" + speedBonus},
            {"Efficiency Bonus",  "+" + effBonus},
        };
        for (String[] row : breakdown) {
            addBonusRow(bonusCard, row[0], row[1], false);
        }
        bonusCard.add(Box.createRigidArea(new Dimension(0, 6)));
        JSeparator totalSep = separator();
        totalSep.setMaximumSize(new Dimension(Short.MAX_VALUE, 1));
        bonusCard.add(totalSep);
        bonusCard.add(Box.createRigidArea(new Dimension(0, 6)));
        addBonusRow(bonusCard, "TOTAL", String.valueOf(score), true);

        content.add(bonusCard);
        content.add(Box.createRigidArea(new Dimension(0, 18)));

        // ── Button row: Menu | Replay | NEXT → ───────────────────────────────
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setMaximumSize(new Dimension(Short.MAX_VALUE, 48));
        btnRow.setAlignmentX(CENTER_ALIGNMENT);

        ManorButton menuBtn = new ManorButton("Menu", ManorButton.Style.SECONDARY);
        menuBtn.setPreferredSize(new Dimension(110, 42));
        menuBtn.addActionListener(e -> { dialog.dispose(); exitToMenu(); });

        ManorButton replayBtn = new ManorButton("Replay", ManorButton.Style.SECONDARY);
        replayBtn.setPreferredSize(new Dimension(116, 42));
        replayBtn.addActionListener(e -> { dialog.dispose(); restartLevel(); });

        ScreenManager sm = ScreenManager.getInstance();
        int nextStage = currentConfig.getStageNum();
        int nextLevel = currentConfig.getLevelNum() + 1;
        if (nextLevel > 5) { nextStage++; nextLevel = 1; }

        if (nextStage <= 10) {
            final int ns = nextStage, nl = nextLevel;
            ManorButton nextBtn = new ManorButton("Next Level", ManorButton.Style.PRIMARY);
            nextBtn.setPreferredSize(new Dimension(126, 42));
            nextBtn.addActionListener(e -> { dialog.dispose(); sm.navigateToGameplay(ns, nl); });
            btnRow.add(menuBtn);
            btnRow.add(replayBtn);
            btnRow.add(nextBtn);
        } else {
            ManorButton grandBtn = new ManorButton("Grand Finale!", ManorButton.Style.PRIMARY);
            grandBtn.setPreferredSize(new Dimension(140, 42));
            grandBtn.addActionListener(e -> { dialog.dispose(); sm.navigate(ScreenManager.Screen.GRAND_FINALE); });
            btnRow.add(menuBtn);
            btnRow.add(replayBtn);
            btnRow.add(grandBtn);
        }
        content.add(btnRow);

        overlay.add(content);
        dialog.add(overlay);
        dialog.setSize(MainFrame.getInstance().getSize());
        dialog.setLocationRelativeTo(MainFrame.getInstance());
        dialog.setVisible(true);
    }

    /** Adds a row to the bonus breakdown card. */
    private void addBonusRow(JPanel parent, String label, String value, boolean bold) {
        JPanel row = new JPanel(new BorderLayout(0, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Short.MAX_VALUE, 22));
        row.setBorder(new EmptyBorder(1, 0, 1, 0));
        Font f = bold ? AppFonts.bodyBold() : AppFonts.body();
        Color labelCol = bold ? AppColors.PARCHMENT : AppColors.TEXT_SECONDARY;
        Color valCol   = bold ? AppColors.GOLD_LIGHT : AppColors.withAlpha(AppColors.GOLD_LIGHT, 200);
        row.add(styledLabel(label, f, labelCol), BorderLayout.WEST);
        row.add(styledLabel(value, f, valCol), BorderLayout.EAST);
        parent.add(row);
    }



    private void showLevelFailed(String reason) {
        stopTimer();
        levelActive = false;
        boardPanel.setInteractionEnabled(false);

        JDialog dialog = new JDialog(MainFrame.getInstance(), "Level Failed", true);
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        JPanel content = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Drop shadow
                g2.setColor(new Color(0, 0, 0, 90));
                g2.fill(new RoundRectangle2D.Float(5, 7, getWidth() - 5, getHeight() - 5, 24, 24));
                GradientPaint gp = new GradientPaint(0, 0, new Color(0x300808),
                    0, getHeight(), AppColors.SURFACE_ELEVATED);
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 5, getHeight() - 5, 24, 24));
                g2.setColor(AppColors.ERROR);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 6, getHeight() - 6, 24, 24));
                g2.dispose();
            }
        };
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(32, 44, 32, 44));
        content.setPreferredSize(new Dimension(350, 320));

        addCentered(content, styledLabel("LEVEL FAILED", AppFonts.displaySmall(), AppColors.ERROR));
        content.add(Box.createRigidArea(new Dimension(0, 12)));
        addCentered(content, styledLabel(reason, AppFonts.body(), AppColors.PARCHMENT));
        content.add(Box.createRigidArea(new Dimension(0, 22)));

        ManorButton retryBtn = new ManorButton("Try Again", ManorButton.Style.PRIMARY);
        retryBtn.setAlignmentX(CENTER_ALIGNMENT);
        retryBtn.addActionListener(e -> { dialog.dispose(); restartLevel(); }); // Bug 3 fix: restartLevel resets timer
        content.add(retryBtn);
        content.add(Box.createRigidArea(new Dimension(0, 8)));

        ManorButton levelSelectBtn = new ManorButton("Level Select", ManorButton.Style.SECONDARY);
        levelSelectBtn.setAlignmentX(CENTER_ALIGNMENT);
        levelSelectBtn.addActionListener(e -> { dialog.dispose(); exitToLevelSelect(); });
        content.add(levelSelectBtn);
        content.add(Box.createRigidArea(new Dimension(0, 8)));

        ManorButton menuBtn = new ManorButton("Main Menu", ManorButton.Style.GHOST);
        menuBtn.setAlignmentX(CENTER_ALIGNMENT);
        menuBtn.addActionListener(e -> { dialog.dispose(); exitToMenu(); });
        content.add(menuBtn);

        dialog.add(content);
        dialog.pack();
        dialog.setLocationRelativeTo(MainFrame.getInstance());
        dialog.setVisible(true);
    }

    // ─── Score popup animations ───────────────────────────────────────────────

    private void addScorePopup(int row, int col, String text) {
        scorePopups.add(new ScorePopup(row, col, text));
        if (popupTimer == null || !popupTimer.isRunning()) {
            popupTimer = new javax.swing.Timer(50, e -> {
                scorePopups.removeIf(p -> p.alpha <= 0);
                scorePopups.forEach(p -> p.update());
                boardPanel.repaint();
                if (scorePopups.isEmpty()) ((javax.swing.Timer) e.getSource()).stop();
            });
            popupTimer.start();
        }
    }

    // ─── Utility ─────────────────────────────────────────────────────────────

    private void addCentered(JPanel panel, JLabel label) {
        label.setAlignmentX(CENTER_ALIGNMENT);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(label);
    }

    Board getBoard()                            { return board; }
    BoardManager getBoardManager()              { return boardManager; }
    HintEngine.HintResult getCurrentHint()      { return currentHint; }
    List<ScorePopup> getScorePopups()           { return scorePopups; }

    // ─── Score popup value object ─────────────────────────────────────────────

    static class ScorePopup {
        int row, col;
        String text;
        float y = 0;
        float alpha = 1f;

        ScorePopup(int row, int col, String text) {
            this.row = row;
            this.col = col;
            this.text = text;
        }

        void update() {
            y -= 1.5f;
            alpha -= 0.03f;
        }
    }

    // ─── Inner Goal Display Panel ─────────────────────────────────────────────

    class GoalDisplayPanel extends JPanel {
        private Goal currentGoal;

        GoalDisplayPanel() {
            setOpaque(false);
        }

        void setGoal(Goal goal) {
            this.currentGoal = goal;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

            // ── Panel background (dark warm chocolate) ───────────────────────
            g2.setColor(AppColors.withAlpha(AppColors.SURFACE, 230));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 60));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());

            int panW = getWidth();
            int pad = 12;
            int y = 14;

            // ── "GOALS 0/N" header ────────────────────────────────────────────
            g2.setFont(AppFonts.bodyBold());
            g2.setColor(AppColors.PARCHMENT);
            g2.drawString("GOALS", pad, y);
            if (currentGoal != null) {
                int total = currentGoal.getSubGoals().size();
                long done = currentGoal.getSubGoals().stream().filter(SubGoal::isCompleted).count();
                String counter = done + "/" + total;
                g2.setColor(AppColors.TEXT_TERTIARY);
                g2.setFont(AppFonts.bodySmall());
                g2.drawString(counter, panW - pad - g2.getFontMetrics().stringWidth(counter), y);
            }
            y += 8;

            // Gold separator
            g2.setColor(AppColors.withAlpha(AppColors.GOLD_BORDER, 80));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(pad, y, panW - pad, y);
            y += 10;

            if (currentGoal != null) {
                // ── Goal rows ─────────────────────────────────────────────────
                for (SubGoal sg : currentGoal.getSubGoals()) {
                    Item target = sg.getTargetItem();
                    boolean done = sg.isCompleted();

                    // Row card bg
                    int rowH = 60;
                    g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 180));
                    g2.fill(new RoundRectangle2D.Float(pad, y, panW - pad * 2, rowH, 10, 10));
                    g2.setColor(done ? AppColors.withAlpha(AppColors.SUCCESS, 100)
                                     : AppColors.withAlpha(AppColors.SEPARATOR, 120));
                    g2.setStroke(new BasicStroke(1f));
                    g2.draw(new RoundRectangle2D.Float(pad, y, panW - pad * 2, rowH, 10, 10));

                    // Item icon (small)
                    int iconSz = 36;
                    java.awt.image.BufferedImage icon = com.mergemanor.assets.AssetManager.getItemIcon(target, iconSz);
                    g2.drawImage(icon, pad + 6, y + (rowH - iconSz) / 2, null);

                    // Done checkmark
                    if (done) {
                        g2.setColor(AppColors.SUCCESS);
                        g2.setFont(AppFonts.bodyBold());
                        g2.drawString("✓", pad + 6, y + (rowH + 12) / 2);
                    }

                    // Item name
                    int textX = pad + iconSz + 12;
                    g2.setFont(AppFonts.bodyBold());
                    g2.setColor(done ? AppColors.SUCCESS : AppColors.PARCHMENT);
                    g2.drawString(target.getName(), textX, y + 20);

                    // Progress fraction
                    g2.setFont(AppFonts.bodySmall());
                    g2.setColor(done ? AppColors.SUCCESS : AppColors.TEXT_TERTIARY);
                    g2.drawString(sg.getCurrentQty() + " / " + sg.getRequiredQty(), textX, y + 36);

                    y += rowH + 8;
                }

                // ── Time Budget bar ────────────────────────────────────────────
                y += 4;
                g2.setColor(AppColors.GOLD);
                g2.setFont(AppFonts.caption());
                g2.drawString("TIME BUDGET", pad, y);
                String timeStr = remainingSeconds > 0
                    ? String.format("%d:%02d", remainingSeconds / 60, remainingSeconds % 60)
                    : "0:00";
                FontMetrics tfm = g2.getFontMetrics();
                g2.setColor(AppColors.TEAL_HINT);
                g2.drawString(timeStr, panW - pad - tfm.stringWidth(timeStr), y);
                y += 8;

                int barW = panW - pad * 2;
                int barH = 7;
                g2.setColor(AppColors.withAlpha(AppColors.SURFACE_CARD, 220));
                g2.fillRoundRect(pad, y, barW, barH, 6, 6);
                if (currentConfig != null && currentConfig.getTimeLimitSeconds() > 0) {
                    float pct = Math.min(1f, (float) remainingSeconds / currentConfig.getTimeLimitSeconds());
                    g2.setColor(pct > 0.4f ? AppColors.SUCCESS : pct > 0.2f ? AppColors.WARNING : AppColors.ERROR);
                    g2.fillRoundRect(pad, y, (int)(barW * pct), barH, 6, 6);
                }
                y += barH + 18;

                // ── Item Families ──────────────────────────────────────────────
                g2.setFont(AppFonts.bodyBold());
                g2.setColor(AppColors.PARCHMENT);
                g2.drawString("ITEM FAMILIES", pad, y);
                y += 12;

                // Show families from the level config
                if (currentConfig != null) {
                    ItemRegistry reg = ItemRegistry.getInstance();
                    ScreenManager sm = ScreenManager.getInstance();
                    com.mergemanor.model.StageConfig stg = sm.getConfigurator().getStage(currentConfig.getStageNum());
                    if (stg != null) {
                        java.util.Set<ItemFamily> shown = new java.util.LinkedHashSet<>();
                        shown.add(stg.getPrimaryFamily());
                        for (ItemFamily fam : ItemFamily.values()) {
                            if (!reg.getFamily(fam).isEmpty()) shown.add(fam);
                        }
                        Color[] famColors = {AppColors.STAGE_WOOD, AppColors.STAGE_GARDEN,
                            AppColors.STAGE_KITCHEN, AppColors.STAGE_LIBRARY, AppColors.STAGE_TREASURE};
                        int ci = 0;
                        for (ItemFamily fam : shown) {
                            if (ci >= 5 || y > getHeight() - 20) break;
                            Color famCol = famColors[ci % famColors.length];
                            boolean isPrimary = fam == stg.getPrimaryFamily();
                            // Dot
                            g2.setColor(famCol);
                            g2.fillOval(pad, y - 8, 8, 8);
                            // Name
                            g2.setFont(isPrimary ? AppFonts.bodyBold() : AppFonts.bodySmall());
                            g2.setColor(isPrimary ? famCol : AppColors.TEXT_TERTIARY);
                            g2.drawString(fam.name().charAt(0) + fam.name().substring(1).toLowerCase(), pad + 12, y);
                            if (isPrimary) {
                                g2.setColor(AppColors.withAlpha(famCol, 160));
                                g2.setFont(AppFonts.caption());
                                g2.drawString("···", panW - pad - 18, y);
                            }
                            y += 16;
                            ci++;
                        }
                    }
                }
            }

            g2.dispose();
        }
    }


    // ─── Inner Board Panel ────────────────────────────────────────────────────

    class BoardPanel extends JPanel {

        private boolean interactionEnabled = true;

        // Track which cells are flashing invalid
        private final Set<String> invalidFlashCells = new HashSet<>();
        private javax.swing.Timer flashTimer;

        // Animation variables
        private final java.util.List<MergeAnimation> activeMergeAnims = new java.util.ArrayList<>();
        private javax.swing.Timer animLoopTimer;

        class MergeAnimation {
            int row, col;
            long startTime;
            long duration = 400; // ms
            java.util.List<Particle> particles = new java.util.ArrayList<>();

            MergeAnimation(int row, int col) {
                this.row = row;
                this.col = col;
                this.startTime = System.currentTimeMillis();
                
                // Spawn explosion particles
                for (int i = 0; i < 12; i++) {
                    double angle = Math.random() * Math.PI * 2;
                    double speed = 1.0 + Math.random() * 2.5;
                    particles.add(new Particle(angle, speed));
                }
            }

            boolean isFinished() {
                return System.currentTimeMillis() - startTime > duration;
            }

            float getProgress() {
                float progress = (float)(System.currentTimeMillis() - startTime) / duration;
                return Math.max(0f, Math.min(1f, progress));
            }
        }

        class Particle {
            double angle;
            double speed;
            Particle(double angle, double speed) {
                this.angle = angle;
                this.speed = speed;
            }
        }

        void triggerMergeAnimation(int row, int col) {
            if (!animationsEnabled) return;
            activeMergeAnims.add(new MergeAnimation(row, col));
            startAnimLoop();
        }

        private void startAnimLoop() {
            if (animLoopTimer == null) {
                animLoopTimer = new javax.swing.Timer(16, e -> {
                    activeMergeAnims.removeIf(MergeAnimation::isFinished);
                    repaint();
                    if (activeMergeAnims.isEmpty()) {
                        animLoopTimer.stop();
                    }
                });
            }
            if (!animLoopTimer.isRunning()) {
                animLoopTimer.start();
            }
        }

        BoardPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(560, 560));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (!interactionEnabled) return;
                    int[] pos = getCell(e.getX(), e.getY());
                    if (pos != null) {
                        onCellClicked(pos[0], pos[1]);
                    }
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (!interactionEnabled) return;
                    int[] pos = getCell(e.getX(), e.getY());
                    if (pos != null && board.isOccupied(pos[0], pos[1])) {
                        dragSourceRow = pos[0];
                        dragSourceCol = pos[1];
                        com.mergemanor.util.SoundManager.getInstance().playDrag();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (!interactionEnabled || !isDragging) {
                        dragSourceRow = -1; dragSourceCol = -1; isDragging = false;
                        return;
                    }
                    int[] pos = getCell(e.getX(), e.getY());
                    if (pos != null && dragSourceRow >= 0) {
                        if (pos[0] != dragSourceRow || pos[1] != dragSourceCol) {
                            onDragMerge(dragSourceRow, dragSourceCol, pos[0], pos[1]);
                        } else {
                            com.mergemanor.util.SoundManager.getInstance().playDrop();
                        }
                    } else {
                        com.mergemanor.util.SoundManager.getInstance().playDrop();
                    }
                    dragSourceRow = -1; dragSourceCol = -1;
                    dragX = -1; dragY = -1;
                    isDragging = false;
                    repaint();
                }
            });

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    if (!interactionEnabled || dragSourceRow < 0) return;
                    isDragging = true;
                    dragX = e.getX();
                    dragY = e.getY();
                    repaint();
                }
            });
        }

        void setInteractionEnabled(boolean enabled) {
            this.interactionEnabled = enabled;
        }

        void refresh() {
            repaint();
        }

        void flashInvalidCell(int row, int col) {
            String key = row + "," + col;
            invalidFlashCells.add(key);
            if (flashTimer != null) flashTimer.stop();
            flashTimer = new javax.swing.Timer(500, e -> {
                invalidFlashCells.clear();
                repaint();
                ((javax.swing.Timer) e.getSource()).stop();
            });
            flashTimer.setRepeats(false);
            flashTimer.start();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int size     = Math.min(getWidth(), getHeight());
            int cellSize = size / Board.ROWS;
            int pad      = 3;
            int arc      = 12;

            int boardOffX = (getWidth()  - Board.COLS * cellSize) / 2;
            int boardOffY = (getHeight() - Board.ROWS * cellSize) / 2;

            // Outer wooden frame shadow
            g2.setColor(new Color(0, 0, 0, 100));
            g2.fillRoundRect(boardOffX - 8, boardOffY - 5,
                Board.COLS * cellSize + 20, Board.ROWS * cellSize + 20, 22, 22);

            // Outer wooden frame
            GradientPaint woodGrain = new GradientPaint(
                boardOffX - 10, boardOffY - 10, AppColors.CHOCOLATE_BROWN,
                boardOffX + Board.COLS * cellSize + 10, boardOffY + Board.ROWS * cellSize + 10, AppColors.CHOCOLATE_DARK);
            g2.setPaint(woodGrain);
            g2.fillRoundRect(boardOffX - 10, boardOffY - 10,
                Board.COLS * cellSize + 24, Board.ROWS * cellSize + 24, 20, 20);

            // Gold inset frame line
            g2.setColor(AppColors.GOLD_BORDER);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(boardOffX - 6, boardOffY - 6,
                Board.COLS * cellSize + 16, Board.ROWS * cellSize + 16, 16, 16);

            // Board cell area background
            g2.setColor(AppColors.BOARD_BG);
            g2.fillRect(boardOffX, boardOffY, Board.COLS * cellSize, Board.ROWS * cellSize);

            BoardCell selectedCell = boardManager != null ? boardManager.getSelectedCell() : null;
            HintEngine.HintResult hint = currentHint;

            for (int r = 0; r < Board.ROWS; r++) {
                for (int c = 0; c < Board.COLS; c++) {
                    int x = boardOffX + c * cellSize + pad;
                    int y = boardOffY + r * cellSize + pad;
                    int w = cellSize - pad * 2;
                    int h = cellSize - pad * 2;

                    BoardCell cell = board.getCell(r, c);
                    boolean isSrc  = isDragging && dragSourceRow == r && dragSourceCol == c;

                    // ─── Determine cell state ─────────────────────────────
                    Color bgColor    = cell.isEmpty() ? AppColors.CELL_EMPTY : AppColors.CELL_OCCUPIED;
                    Color borderColor = AppColors.CELL_BORDER;
                    boolean isSelected = selectedCell != null && selectedCell.getRow() == r && selectedCell.getCol() == c;
                    boolean isHinted   = hint != null &&
                        ((hint.cellA.getRow() == r && hint.cellA.getCol() == c) ||
                         (hint.cellB.getRow() == r && hint.cellB.getCol() == c));
                    boolean isInvalid  = invalidFlashCells.contains(r + "," + c);

                    if (isHinted)   { bgColor = AppColors.withAlpha(AppColors.CELL_HINT, 50); borderColor = AppColors.TEAL_HINT; }
                    if (isInvalid)  { bgColor = AppColors.withAlpha(AppColors.CELL_INVALID, 100); borderColor = AppColors.CELL_INVALID; }
                    if (isSelected) { borderColor = AppColors.CELL_SELECTED; bgColor = AppColors.withAlpha(AppColors.CELL_SELECTED, 40); }

                    // Draw cell background
                    if (!isSrc) {
                        // Outer glow ring / corner brackets
                        if (isSelected) {
                            g2.setColor(AppColors.withAlpha(AppColors.GOLD, 220));
                            g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                            int len = 12; // length of corner arm
                            // Top-left
                            g2.drawLine(x - 1, y + len - 1, x - 1, y - 1);
                            g2.drawLine(x - 1, y - 1, x + len - 1, y - 1);
                            // Top-right
                            g2.drawLine(x + w + 1, y + len - 1, x + w + 1, y - 1);
                            g2.drawLine(x + w + 1, y - 1, x + w - len + 1, y - 1);
                            // Bottom-left
                            g2.drawLine(x - 1, y + h - len + 1, x - 1, y + h + 1);
                            g2.drawLine(x - 1, y + h + 1, x + len - 1, y + h + 1);
                            // Bottom-right
                            g2.drawLine(x + w + 1, y + h - len + 1, x + w + 1, y + h + 1);
                            g2.drawLine(x + w + 1, y + h + 1, x + w - len + 1, y + h + 1);
                        } else if (isHinted) {
                            g2.setColor(AppColors.withAlpha(AppColors.TEAL_HINT, 90));
                            g2.setStroke(new BasicStroke(3.5f));
                            g2.drawRoundRect(x - 2, y - 2, w + 4, h + 4, arc + 2, arc + 2);
                        }

                        g2.setColor(bgColor);
                        g2.fillRoundRect(x, y, w, h, arc, arc);
                        g2.setColor(borderColor);
                        g2.setStroke(new BasicStroke(isSelected || isHinted ? 1.8f : 0.8f));
                        g2.drawRoundRect(x, y, w, h, arc, arc);
                    }

                    // Draw item
                    if (cell.isOccupied() && !isSrc) {
                        float scale = 1.0f;
                        if (animationsEnabled) {
                            for (MergeAnimation anim : activeMergeAnims) {
                                if (anim.row == r && anim.col == c) {
                                    float progress = anim.getProgress();
                                    scale = 1.0f + 0.35f * (float)Math.sin(progress * Math.PI);
                                    break;
                                }
                            }
                        }
                        drawItem(g2, cell.getItem(), x, y, w, h, isSelected, scale);
                    }
                }
            }

            // Draw dragged item
            if (isDragging && dragSourceRow >= 0 && dragX >= 0) {
                Item dragItem = board.getItem(dragSourceRow, dragSourceCol);
                if (dragItem != null) {
                    int ds = cellSize - 4;
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));
                    drawItem(g2, dragItem, dragX - ds / 2, dragY - ds / 2, ds, ds, false, 1.0f);
                    g2.setComposite(AlphaComposite.SrcOver);
                }
            }

            // Draw score popups
            g2.setFont(AppFonts.bodyBold());
            for (ScorePopup popup : getScorePopups()) {
                if (popup.alpha <= 0) continue;
                int size2 = Math.min(getWidth(), getHeight());
                int cs    = size2 / Board.ROWS;
                int bx    = (getWidth() - Board.COLS * cs) / 2;
                int by    = (getHeight() - Board.ROWS * cs) / 2;
                int px    = bx + popup.col * cs + cs / 2;
                int py    = by + popup.row * cs + (int) popup.y;

                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, popup.alpha));
                g2.setColor(AppColors.GOLD);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(popup.text, px - fm.stringWidth(popup.text) / 2, py);
                g2.setComposite(AlphaComposite.SrcOver);
            }

            // Draw expanding gold shockwave and gold sparks for active merge animations
            if (animationsEnabled) {
                for (MergeAnimation anim : activeMergeAnims) {
                    float p = anim.getProgress();
                    int cx = boardOffX + anim.col * cellSize + cellSize / 2;
                    int cy = boardOffY + anim.row * cellSize + cellSize / 2;
                    
                    // B. Exploding spark particles
                    for (Particle part : anim.particles) {
                        double dist = p * cellSize * 0.42 * part.speed;
                        int px = (int)(cx + dist * Math.cos(part.angle));
                        int py = (int)(cy + dist * Math.sin(part.angle));
                        int pSize = (int)(5.0f * (1f - p) + 1.5f);
                        
                        g2.setColor(AppColors.GOLD_LIGHT);
                        g2.fillOval(px - pSize/2, py - pSize/2, pSize, pSize);
                    }
                }
            }

            g2.dispose();
        }

        private void drawItem(Graphics2D g2, Item item, int x, int y, int w, int h, boolean selected, float scale) {
            int iconSize = (int)(Math.min(w, h) * 0.82f * scale);
            int ix = x + (w - iconSize) / 2;
            int iy = y + (h - iconSize) / 2;

            // Lift effect for selected item
            if (selected) { iy -= 3; }

            BufferedImage icon = AssetManager.getItemIcon(item, iconSize);
            g2.drawImage(icon, ix, iy, null);
        }

        /** Maps pixel coordinates to a board cell [row, col], or null if outside board. */
        int[] getCell(int px, int py) {
            int size     = Math.min(getWidth(), getHeight());
            int cellSize = size / Board.ROWS;
            int bx       = (getWidth()  - Board.COLS * cellSize) / 2;
            int by       = (getHeight() - Board.ROWS * cellSize) / 2;

            int col = (px - bx) / cellSize;
            int row = (py - by) / cellSize;

            if (row >= 0 && row < Board.ROWS && col >= 0 && col < Board.COLS) {
                return new int[]{row, col};
            }
            return null;
        }
    }
}
