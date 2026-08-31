package com.mergemanor.ui.screens;

import com.mergemanor.assets.AssetManager;
import com.mergemanor.engine.LevelConfigurator;
import com.mergemanor.model.Item;
import com.mergemanor.model.ItemRegistry;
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
 * Stage selection screen — 10 stage cards with high-fidelity visual themes.
 */
public class StageSelectionScreen extends BaseScreen implements ScreenManager.Refreshable {

    private JPanel gridPanel;

    public StageSelectionScreen() {
        buildUI();
    }

    @Override
    public void onShow() {
        refreshCards();
    }

    private void buildUI() {
        setLayout(new BorderLayout());

        // ── Top bar ────────────────────────────────────────────────────────
        JPanel topBar = createTopBar();
        add(topBar, BorderLayout.NORTH);

        // ── Scrollable stage grid ─────────────────────────────────────────
        gridPanel = new JPanel(new GridLayout(2, 5, 20, 20));
        gridPanel.setOpaque(false);
        gridPanel.setBorder(new EmptyBorder(20, 40, 40, 40));

        JScrollPane scroll = new JScrollPane(gridPanel);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        add(scroll, BorderLayout.CENTER);

        refreshCards();
    }

    private JPanel createTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(24, 40, 10, 40));

        JLabel title = styledLabel("Select a Stage", AppFonts.displayMedium(), AppColors.GOLD);
        bar.add(title, BorderLayout.WEST);

        ManorButton backBtn = new ManorButton("← Back", ManorButton.Style.SECONDARY);
        backBtn.addActionListener(e -> ScreenManager.getInstance().navigate(ScreenManager.Screen.MAIN_MENU));
        bar.add(backBtn, BorderLayout.EAST);

        return bar;
    }

    private void refreshCards() {
        if (gridPanel == null) return;
        gridPanel.removeAll();
        LevelConfigurator conf = ScreenManager.getInstance().getConfigurator();
        ScreenManager sm = ScreenManager.getInstance();

        for (StageConfig stage : conf.getAllStages()) {
            gridPanel.add(createStageCard(stage, sm));
        }

        gridPanel.revalidate();
        gridPanel.repaint();
    }

    private JPanel createStageCard(StageConfig stage, ScreenManager sm) {
        int stageNum = stage.getStageNum();
        boolean isUnlocked = sm.isLevelUnlocked(stageNum, 1);

        // Calculate stage stars and completion
        int totalStars = 0, completedLevels = 0;
        for (int l = 1; l <= 5; l++) {
            int s = sm.getStars(stageNum, l);
            if (s > 0) {
                totalStars += s;
                completedLevels++;
            }
        }

        Color themeColor = new Color(stage.getThemeColor()[0], stage.getThemeColor()[1], stage.getThemeColor()[2]);
        String itemId = stage.getPrimaryFamily().name() + "_2";

        JPanel card = new JPanel(new BorderLayout(0, 10)) {
            boolean hovered = false;

            {
                setCursor(isUnlocked ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                if (isUnlocked) {
                    addMouseListener(new MouseAdapter() {
                        @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                        @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
                        @Override public void mouseClicked(MouseEvent e) {
                            sm.navigateToLevelSelect(stageNum);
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
                g2.fillRoundRect(3, 5, w - 6, h - 8, 20, 20);

                // 2. Glossy 3D card background gradient
                Color topC, botC;
                if (!isUnlocked) {
                    topC = new Color(0x271913);
                    botC = new Color(0x130A05);
                } else {
                    topC = hovered ? AppColors.lighten(AppColors.SURFACE_CARD, 0.08f) : AppColors.SURFACE_CARD;
                    botC = AppColors.darken(AppColors.SURFACE_CARD, 0.35f);
                }

                GradientPaint gp = new GradientPaint(0, 0, topC, 0, h, botC);
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, w, h, 20, 20);

                // 3. Bevel Highlights (top/left) and Shadows (bottom/right)
                g2.setStroke(new BasicStroke(1f));
                g2.setColor(new Color(255, 255, 255, isUnlocked ? 40 : 15));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 19, 19); // top light bevel

                // 4. Highlight border
                if (isUnlocked) {
                    g2.setColor(hovered ? AppColors.lighten(themeColor, 0.2f) : AppColors.withAlpha(themeColor, 120));
                    g2.setStroke(new BasicStroke(hovered ? 2.2f : 1.2f));
                    g2.drawRoundRect(0, 0, w - 1, h - 1, 20, 20);

                    // Theme color bar at top
                    g2.setColor(hovered ? AppColors.lighten(themeColor, 0.15f) : themeColor);
                    g2.fillRoundRect(0, 0, w, 10, 20, 20);
                    g2.fillRect(0, 5, w, 5);
                } else {
                    g2.setColor(AppColors.withAlpha(Color.BLACK, 130));
                    g2.fillRoundRect(0, 0, w, h, 20, 20);
                    g2.setColor(AppColors.SEPARATOR);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawRoundRect(0, 0, w - 1, h - 1, 20, 20);
                }

                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(22, 16, 16, 16));

        // Custom Stage Icon Panel (Item Illustration / Lock icon)
        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int size = Math.min(w, h) - 8;
                int x = (w - size) / 2;
                int y = (h - size) / 2;

                Item itemToRender = ItemRegistry.getInstance().getById(itemId);
                if (itemToRender != null) {
                    java.awt.image.BufferedImage img = AssetManager.getItemIcon(itemToRender, size);
                    if (img != null) {
                        if (!isUnlocked) {
                            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
                        }
                        g2.drawImage(img, x, y, null);
                        if (!isUnlocked) {
                            g2.setComposite(AlphaComposite.SrcOver);
                        }
                    }
                }

                if (!isUnlocked) {
                    GameIconRenderer.drawIcon(g2, GameIconRenderer.IconType.LOCK, (w - 36) / 2, (h - 36) / 2, 36, AppColors.TEXT_TERTIARY);
                }
                g2.dispose();
            }
        };
        iconPanel.setOpaque(false);
        iconPanel.setPreferredSize(new Dimension(68, 68));
        card.add(iconPanel, BorderLayout.NORTH);

        // Center info
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        JLabel nameLabel = styledLabel(stage.getStageName(),
            AppFonts.bodyBold(),
            isUnlocked ? AppColors.TEXT_PRIMARY : AppColors.TEXT_TERTIARY);
        nameLabel.setAlignmentX(CENTER_ALIGNMENT);
        info.add(nameLabel);
        info.add(Box.createRigidArea(new Dimension(0, 2)));

        JLabel famLabel = styledLabel(stage.getPrimaryFamily().getDisplayName() + " Family",
            AppFonts.caption(),
            isUnlocked ? AppColors.GOLD : AppColors.TEXT_TERTIARY);
        famLabel.setAlignmentX(CENTER_ALIGNMENT);
        info.add(famLabel);

        card.add(info, BorderLayout.CENTER);

        // Bottom: progress + stars
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);

        String progressText = completedLevels + "/5 levels";
        JLabel progLabel = styledLabel(progressText, AppFonts.caption(),
            isUnlocked ? AppColors.TEXT_SECONDARY : AppColors.TEXT_TERTIARY);
        bottom.add(progLabel, BorderLayout.WEST);

        if (isUnlocked) {
            JPanel starsPane = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0)) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    GameIconRenderer.drawIcon((Graphics2D) g, GameIconRenderer.IconType.STAR, 0, 2, 14, AppColors.GOLD);
                }
            };
            starsPane.setOpaque(false);
            starsPane.setPreferredSize(new Dimension(48, 20));
            JLabel starLabel = styledLabel(String.valueOf(totalStars), AppFonts.caption(), AppColors.GOLD);
            starsPane.add(starLabel);
            bottom.add(starsPane, BorderLayout.EAST);
        }

        card.add(bottom, BorderLayout.SOUTH);

        return card;
    }
}
