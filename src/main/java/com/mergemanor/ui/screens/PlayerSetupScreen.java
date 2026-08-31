package com.mergemanor.ui.screens;

import com.mergemanor.db.PlayerDAO;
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
import java.awt.event.ActionEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * First-time player setup screen.
 * If a player already exists in DB, loads them and skips setup.
 */
public class PlayerSetupScreen extends BaseScreen {

    private JTextField nameField;
    private int selectedAvatar = 0;

    public PlayerSetupScreen() {
        setLayout(new GridBagLayout());
        checkExistingPlayer();
    }

    private void checkExistingPlayer() {
        buildUI();
    }

    private void buildUI() {
        removeAll();

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.gridx = 0;

        // ── Title ──────────────────────────────────────────────────────────
        gbc.gridy = 0;
        JLabel title = styledLabel("Welcome to", AppFonts.displaySmall(), AppColors.TEXT_SECONDARY);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        add(title, gbc);

        gbc.gridy = 1;
        JLabel logo = styledLabel("MERGE MANOR", AppFonts.displayLarge(), AppColors.GOLD);
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        add(logo, gbc);

        gbc.gridy = 2;
        add(vSpace(20), gbc);

        // ── Card ───────────────────────────────────────────────────────────
        gbc.gridy = 3;
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Premium background gradient
                GradientPaint gp = new GradientPaint(0, 0, AppColors.CHOCOLATE_BROWN,
                                                     0, getHeight(), AppColors.CHOCOLATE_DARK);
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.setColor(AppColors.GOLD_BORDER);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 20, 20));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(30, 40, 30, 40));
        card.setPreferredSize(new Dimension(440, 440));

        // Avatar selection
        JLabel avatarPrompt = styledLabel("Choose your avatar", AppFonts.bodyBold(), AppColors.PARCHMENT);
        avatarPrompt.setAlignmentX(CENTER_ALIGNMENT);
        card.add(avatarPrompt);
        card.add(Box.createRigidArea(new Dimension(0, 16)));

        JPanel avatarRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        avatarRow.setOpaque(false);
        JButton[] avatarBtns = new JButton[6];
        for (int i = 0; i < 6; i++) {
            final int idx = i;
            JButton btn = createAvatarButton(i, i == 0);
            btn.addActionListener(e -> {
                selectedAvatar = idx;
                for (int j = 0; j < avatarBtns.length; j++) {
                    updateAvatarButtonState(avatarBtns[j], j == idx);
                }
            });
            avatarBtns[i] = btn;
            avatarRow.add(btn);
        }
        card.add(avatarRow);
        card.add(Box.createRigidArea(new Dimension(0, 24)));

        // Name input
        JLabel namePrompt = styledLabel("Enter your name", AppFonts.bodyBold(), AppColors.PARCHMENT);
        namePrompt.setAlignmentX(CENTER_ALIGNMENT);
        card.add(namePrompt);
        card.add(Box.createRigidArea(new Dimension(0, 8)));

        nameField = new JTextField(20);
        nameField.setFont(AppFonts.body().deriveFont(16f));
        nameField.setForeground(AppColors.TEXT_PRIMARY);
        nameField.setBackground(AppColors.SURFACE_CARD);
        nameField.setCaretColor(AppColors.GOLD);
        nameField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(AppColors.GOLD_BORDER, 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        nameField.setMaximumSize(new Dimension(320, 40));
        nameField.setAlignmentX(CENTER_ALIGNMENT);
        nameField.setHorizontalAlignment(JTextField.CENTER);
        nameField.setText("Manor Lord");
        nameField.selectAll();
        card.add(nameField);
        card.add(Box.createRigidArea(new Dimension(0, 24)));

        // Start button
        ManorButton startBtn = new ManorButton("Begin Your Journey", ManorButton.Style.PRIMARY);
        startBtn.setAlignmentX(CENTER_ALIGNMENT);
        startBtn.setMaximumSize(new Dimension(280, 48));
        startBtn.addActionListener(this::onStartClicked);
        card.add(startBtn);

        add(card, gbc);
        revalidate();
        repaint();
    }

    private JButton createAvatarButton(int avatarIdx, boolean selected) {
        JButton btn = new JButton("") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean sel = isSelected();
                g2.setColor(sel ? AppColors.withAlpha(AppColors.GOLD, 80)
                                : AppColors.SURFACE_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));

                // Draw selection border outline
                g2.setColor(sel ? AppColors.GOLD : AppColors.SEPARATOR);
                g2.setStroke(new BasicStroke(sel ? 2f : 1f));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 12, 12));

                // Draw Custom Vector Avatar
                GameIconRenderer.drawAvatar(g2, avatarIdx, 4, 4, getWidth() - 8, AppColors.GOLD);
                g2.dispose();
            }
        };
        btn.setPreferredSize(new Dimension(56, 56));
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        updateAvatarButtonState(btn, selected);
        return btn;
    }

    private void updateAvatarButtonState(JButton btn, boolean selected) {
        btn.setSelected(selected);
        btn.repaint();
    }

    private void onStartClicked(ActionEvent e) {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            name = "Manor Lord";
        }
        if (name.length() > 20) name = name.substring(0, 20);

        final String playerName = name;

        SwingWorker<Player, Void> worker = new SwingWorker<>() {
            @Override
            protected Player doInBackground() {
                PlayerDAO dao = new PlayerDAO();
                Player existing = dao.loadPlayerByName(playerName);
                if (existing != null) {
                    return existing;
                }
                return dao.createPlayer(playerName, selectedAvatar);
            }

            @Override
            protected void done() {
                try {
                    Player player = get();
                    MainFrame.getInstance().setCurrentPlayer(player);
                    ScreenManager.getInstance().loadProgress();
                    // Initialize achievements
                    new com.mergemanor.db.AchievementDAO().initAchievements(player.getId());
                    
                    // Determine where to navigate: existing players with progress go directly to MAIN_MENU
                    if (player.getLevelsCompleted() > 0 || player.getCurrentStage() > 1 || player.getCurrentLevel() > 1) {
                        ScreenManager.getInstance().navigate(ScreenManager.Screen.MAIN_MENU);
                    } else {
                        ScreenManager.getInstance().navigate(ScreenManager.Screen.ONBOARDING);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PlayerSetupScreen.this,
                        "Could not save player. Game will run in offline mode.",
                        "Database Warning", JOptionPane.WARNING_MESSAGE);
                    Player offlinePlayer = new Player();
                    offlinePlayer.setName(playerName);
                    offlinePlayer.setAvatarIndex(selectedAvatar);
                    MainFrame.getInstance().setCurrentPlayer(offlinePlayer);
                    ScreenManager.getInstance().navigate(ScreenManager.Screen.ONBOARDING);
                }
            }
        };
        worker.execute();
    }
}
