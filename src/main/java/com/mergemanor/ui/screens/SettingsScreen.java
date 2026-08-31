package com.mergemanor.ui.screens;

import com.mergemanor.db.SettingsDAO;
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
 * Settings screen with music, sound, animations, notifications toggles.
 * Persists settings to the database.
 */
public class SettingsScreen extends BaseScreen implements ScreenManager.Refreshable {

    private final SettingsDAO settingsDAO;

    private JToggleButton musicToggle;
    private JToggleButton soundToggle;
    private JToggleButton animToggle;
    private JToggleButton notifyToggle;
    private com.mergemanor.ui.components.ManorSlider musicSlider;
    private com.mergemanor.ui.components.ManorSlider soundSlider;

    public SettingsScreen() {
        this.settingsDAO = new SettingsDAO();
        buildUI();
    }

    @Override
    public void onShow() {
        loadSettingsFromDB();
    }

    private void buildUI() {
        setLayout(new BorderLayout());

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(20, 40, 10, 40));
        topBar.add(styledLabel("Settings", AppFonts.displayMedium(), AppColors.GOLD), BorderLayout.WEST);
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

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(10, 80, 40, 80));

        // Settings rows
        musicToggle  = createToggleButton(true);
        soundToggle  = createToggleButton(true);
        animToggle   = createToggleButton(true);
        notifyToggle = createToggleButton(true);

        com.mergemanor.util.SoundManager sm = com.mergemanor.util.SoundManager.getInstance();
        musicSlider  = new com.mergemanor.ui.components.ManorSlider(0, 100, sm.getMusicVolume());
        soundSlider  = new com.mergemanor.ui.components.ManorSlider(0, 100, sm.getSoundVolume());

        content.add(buildVolumeSettingRow("Background Music", "Relaxing manor ambience", musicToggle, musicSlider));
        content.add(Box.createRigidArea(new Dimension(0, 8)));
        content.add(buildVolumeSettingRow("Sound Effects", "Merge and UI sounds", soundToggle, soundSlider));
        content.add(Box.createRigidArea(new Dimension(0, 8)));
        content.add(buildSettingRow("Animations", "Merge effects and transitions", animToggle));
        content.add(Box.createRigidArea(new Dimension(0, 8)));
        content.add(buildSettingRow("Notifications", "Achievement and progress alerts", notifyToggle));
        content.add(Box.createRigidArea(new Dimension(0, 30)));

        // Danger zone
        JLabel dangerTitle = styledLabel("Danger Zone", AppFonts.bodyBold(), AppColors.ERROR);
        dangerTitle.setAlignmentX(LEFT_ALIGNMENT);
        content.add(dangerTitle);
        content.add(Box.createRigidArea(new Dimension(0, 10)));

        ManorButton resetBtn = new ManorButton("🗑  Reset All Progress", ManorButton.Style.DANGER);
        resetBtn.setAlignmentX(LEFT_ALIGNMENT);
        resetBtn.setMaximumSize(new Dimension(280, 48));
        resetBtn.addActionListener(e -> confirmReset());
        content.add(resetBtn);

        content.add(Box.createRigidArea(new Dimension(0, 8)));
        JLabel resetWarning = styledLabel("This will permanently delete all your progress, leaderboard records and achievements.",
            AppFonts.caption(), AppColors.TEXT_TERTIARY);
        resetWarning.setAlignmentX(LEFT_ALIGNMENT);
        content.add(resetWarning);

        add(content, BorderLayout.CENTER);
    }

    private JPanel buildSettingRow(String title, String subtitle, JToggleButton toggle) {
        JPanel row = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.SURFACE_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();
            }
        };
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(14, 18, 14, 18));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

        JPanel textGroup = new JPanel(new GridLayout(2, 1, 0, 2));
        textGroup.setOpaque(false);
        textGroup.add(styledLabel(title, AppFonts.bodyBold(), AppColors.TEXT_PRIMARY));
        textGroup.add(styledLabel(subtitle, AppFonts.caption(), AppColors.TEXT_TERTIARY));
        row.add(textGroup, BorderLayout.CENTER);
        row.add(toggle, BorderLayout.EAST);

        return row;
    }

    private JPanel buildVolumeSettingRow(String title, String subtitle, JToggleButton toggle, com.mergemanor.ui.components.ManorSlider slider) {
        JPanel row = new JPanel(new BorderLayout(12, 6)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppColors.SURFACE_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.dispose();
            }
        };
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(12, 18, 12, 18));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        JPanel topPanel = new JPanel(new BorderLayout(12, 0));
        topPanel.setOpaque(false);

        JPanel textGroup = new JPanel(new GridLayout(2, 1, 0, 2));
        textGroup.setOpaque(false);
        textGroup.add(styledLabel(title, AppFonts.bodyBold(), AppColors.TEXT_PRIMARY));
        textGroup.add(styledLabel(subtitle, AppFonts.caption(), AppColors.TEXT_TERTIARY));
        topPanel.add(textGroup, BorderLayout.CENTER);
        topPanel.add(toggle, BorderLayout.EAST);

        row.add(topPanel, BorderLayout.NORTH);

        JPanel sliderPanel = new JPanel(new BorderLayout(8, 0));
        sliderPanel.setOpaque(false);
        sliderPanel.add(slider, BorderLayout.CENTER);

        JLabel valLbl = styledLabel(slider.getValue() + "%", AppFonts.bodySmall(), AppColors.GOLD_LIGHT);
        valLbl.setPreferredSize(new Dimension(36, 20));
        valLbl.setHorizontalAlignment(SwingConstants.RIGHT);
        sliderPanel.add(valLbl, BorderLayout.EAST);

        slider.addChangeListener(e -> {
            valLbl.setText(slider.getValue() + "%");
            if (slider == musicSlider) {
                com.mergemanor.util.SoundManager.getInstance().setMusicVolume(slider.getValue());
            } else if (slider == soundSlider) {
                com.mergemanor.util.SoundManager.getInstance().setSoundVolume(slider.getValue());
            }
        });

        row.add(sliderPanel, BorderLayout.SOUTH);

        return row;
    }

    private JToggleButton createToggleButton(boolean defaultOn) {
        JToggleButton toggle = new JToggleButton(defaultOn ? "ON" : "OFF", defaultOn) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = isSelected() ? AppColors.EMERALD : AppColors.SURFACE;
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.setColor(isSelected() ? AppColors.TEXT_PRIMARY : AppColors.TEXT_TERTIARY);
                g2.setFont(AppFonts.bodyBold().deriveFont(12f));
                FontMetrics fm = g2.getFontMetrics();
                String text = isSelected() ? "ON" : "OFF";
                g2.drawString(text, (getWidth() - fm.stringWidth(text)) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        toggle.setOpaque(false);
        toggle.setContentAreaFilled(false);
        toggle.setBorderPainted(false);
        toggle.setFocusPainted(false);
        toggle.setPreferredSize(new Dimension(60, 28));
        toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggle.addActionListener(e -> {
            toggle.setText(toggle.isSelected() ? "ON" : "OFF");
            toggle.repaint();
            saveSettingsToDB();
        });
        return toggle;
    }

    private void loadSettingsFromDB() {
        Player player = MainFrame.getInstance().getCurrentPlayer();
        if (player == null) return;

        new Thread(() -> {
            boolean[] s = { true, true, true, true };
            com.mergemanor.util.SoundManager sm = com.mergemanor.util.SoundManager.getInstance();
            if (player.getId() > 0 && com.mergemanor.db.DatabaseManager.getInstance().isAvailable()) {
                s = settingsDAO.loadSettings(player.getId());
            } else {
                s[0] = sm.isMusicEnabled();
                s[1] = sm.isSoundEnabled();
            }

            final boolean[] finalS = s;
            SwingUtilities.invokeLater(() -> {
                if (musicToggle != null) {
                    musicToggle.setSelected(finalS[0]);
                    musicToggle.setText(finalS[0] ? "ON" : "OFF");
                }
                if (soundToggle != null) {
                    soundToggle.setSelected(finalS[1]);
                    soundToggle.setText(finalS[1] ? "ON" : "OFF");
                }
                if (animToggle != null) {
                    animToggle.setSelected(finalS[2]);
                    animToggle.setText(finalS[2] ? "ON" : "OFF");
                }
                if (notifyToggle != null) {
                    notifyToggle.setSelected(finalS[3]);
                    notifyToggle.setText(finalS[3] ? "ON" : "OFF");
                }

                if (musicSlider != null) {
                    musicSlider.setValue(sm.getMusicVolume());
                }
                if (soundSlider != null) {
                    soundSlider.setValue(sm.getSoundVolume());
                }

                repaint();
            });
        }, "Load-Settings").start();
    }

    private void saveSettingsToDB() {
        Player player = MainFrame.getInstance().getCurrentPlayer();
        if (player == null) return;

        if (musicToggle == null || soundToggle == null || animToggle == null || notifyToggle == null) return;

        boolean music = musicToggle.isSelected();
        boolean sound = soundToggle.isSelected();
        boolean anim  = animToggle.isSelected();
        boolean notify = notifyToggle.isSelected();

        com.mergemanor.util.SoundManager.getInstance().setMusicEnabled(music);
        com.mergemanor.util.SoundManager.getInstance().setSoundEnabled(sound);

        if (player.getId() > 0 && com.mergemanor.db.DatabaseManager.getInstance().isAvailable()) {
            new Thread(() -> {
                settingsDAO.saveSettings(player.getId(), music, sound, anim, notify);
            }, "Save-Settings").start();
        }
    }

    private void confirmReset() {
        int choice = JOptionPane.showOptionDialog(
            MainFrame.getInstance(),
            "This will permanently delete ALL progress, including:\n• All level completions and stars\n• Leaderboard records\n• Achievements\n• Player profile\n\nThis action CANNOT be undone.",
            "Confirm Reset Progress",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE,
            null,
            new String[]{ "Yes, Delete Everything", "Cancel" },
            "Cancel");

        if (choice == 0) {
            doResetProgress();
        }
    }

    private void doResetProgress() {
        Player player = MainFrame.getInstance().getCurrentPlayer();
        if (player == null) {
            JOptionPane.showMessageDialog(MainFrame.getInstance(),
                "No player data to reset.", "Reset", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                if (player.getId() > 0 && com.mergemanor.db.DatabaseManager.getInstance().isAvailable()) {
                    ScreenManager.getInstance().getPlayerDAO().deletePlayer(player.getId());
                }
                return null;
            }

            @Override
            protected void done() {
                MainFrame.getInstance().setCurrentPlayer(null);
                ScreenManager.getInstance().replaceScreen(ScreenManager.Screen.PLAYER_SETUP);
                ScreenManager.getInstance().navigate(ScreenManager.Screen.PLAYER_SETUP);
            }
        };
        worker.execute();
    }
}
