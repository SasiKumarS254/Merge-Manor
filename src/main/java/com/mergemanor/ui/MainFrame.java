package com.mergemanor.ui;

import com.mergemanor.model.Player;
import com.mergemanor.util.AppColors;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * The main application window. Uses CardLayout to manage all screens.
 * Only one instance exists — accessed via ScreenManager.
 * Handles clean shutdown saving.
 */
public class MainFrame extends JFrame {

    private static MainFrame instance;

    private final JPanel     cardContainer;
    private final CardLayout cardLayout;

    private Player currentPlayer;

    private MainFrame() {
        super("Merge Manor");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setPreferredSize(new Dimension(1440, 900));
        setMinimumSize(new Dimension(1280, 800));

        // Dark background visible briefly during transitions
        getContentPane().setBackground(AppColors.BACKGROUND);

        cardLayout    = new CardLayout();
        cardContainer = new JPanel(cardLayout);
        cardContainer.setBackground(AppColors.BACKGROUND);
        cardContainer.setOpaque(true);

        add(cardContainer, BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);

        // Safe exit handler on window close
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdownAndSave();
            }
        });
    }

    public static synchronized MainFrame getInstance() {
        if (instance == null) instance = new MainFrame();
        return instance;
    }

    /** Registers a screen panel under a named card. */
    public void addScreen(String name, JPanel screen) {
        cardContainer.add(screen, name);
    }

    /** Removes a screen panel component from the container. */
    public void removeScreen(Component screen) {
        cardContainer.remove(screen);
    }

    /** Shows the screen with the given name. */
    public void showScreen(String name) {
        cardLayout.show(cardContainer, name);
        cardContainer.revalidate();
        cardContainer.repaint();
    }

    /** Refreshes the entire frame. */
    public void refresh() {
        cardContainer.revalidate();
        cardContainer.repaint();
    }

    /**
     * Synchronously saves all persistent data and shuts down cleanly.
     */
    public void shutdownAndSave() {
        try {
            ScreenManager sm = ScreenManager.getInstance();
            // 1. Save mid-level active board state if playing
            sm.saveActiveGameplayIfAny();

            // 2. Save player progress details
            Player player = currentPlayer;
            if (player != null && player.getId() > 0) {
                sm.getPlayerDAO().savePlayer(player);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        } finally {
            // Wait for all queued background saves to finish
            ScreenManager.getInstance().shutdownExecutor();
            // 3. Flush & Close DB connection cleanly
            com.mergemanor.db.DatabaseManager.getInstance().close();
            System.exit(0);
        }
    }

    public Player getCurrentPlayer()         { return currentPlayer; }
    public void   setCurrentPlayer(Player p) { this.currentPlayer = p; }
    public JPanel getCardContainer()         { return cardContainer; }
}
