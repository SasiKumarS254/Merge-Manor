package com.mergemanor.ui;

import com.mergemanor.db.*;
import com.mergemanor.engine.LevelConfigurator;
import com.mergemanor.model.*;
import com.mergemanor.ui.screens.*;

import javax.swing.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Central screen routing controller.
 * All navigation calls go through ScreenManager.navigate(ScreenName).
 * Screens are lazily created and registered on first use.
 */
public class ScreenManager {

    public enum Screen {
        SPLASH, PLAYER_SETUP, ONBOARDING, MAIN_MENU,
        STAGE_SELECT, LEVEL_SELECT, GAMEPLAY,
        LEADERBOARD, PROFILE, ACHIEVEMENTS, STATISTICS, SETTINGS,
        GRAND_FINALE
    }

    private static ScreenManager instance;
    private final MainFrame frame;
    private final Map<Screen, JPanel> screens = new HashMap<>();

    // Current navigation context
    private int selectedStage = 1;
    private int selectedLevel = 1;
    private Screen currentScreen = Screen.SPLASH;
    private Screen previousScreen = Screen.MAIN_MENU;

    public Screen getPreviousScreen() {
        return previousScreen;
    }

    public void setPreviousScreen(Screen screen) {
        this.previousScreen = screen;
    }

    // DAO references (injected here for screens to use)
    private final PlayerDAO         playerDAO;
    private final LevelProgressDAO  progressDAO;
    private final LeaderboardDAO    leaderboardDAO;
    private final AchievementDAO    achievementDAO;
    private final LevelConfigurator configurator;

    // Persistent progress cache [stage][level]
    private int[][] progressStars;

    // Background single-threaded save queue to prevent EDT freezing
    private final java.util.concurrent.ExecutorService saveExecutor = 
        java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Save-Executor");
            t.setDaemon(true);
            return t;
        });

    private ScreenManager() {
        this.frame          = MainFrame.getInstance();
        this.playerDAO      = new PlayerDAO();
        this.progressDAO    = new LevelProgressDAO();
        this.leaderboardDAO = new LeaderboardDAO();
        this.achievementDAO = new AchievementDAO();
        this.configurator   = LevelConfigurator.getInstance();
        this.progressStars  = new int[11][6];
    }

    /**
     * Checks if GameplayScreen is active and triggers synchronous state saving.
     */
    public void saveActiveGameplayIfAny() {
        JPanel gameplayScreen = screens.get(Screen.GAMEPLAY);
        if (gameplayScreen instanceof GameplayScreen) {
            ((GameplayScreen) gameplayScreen).saveActiveLevelState();
        }
    }

    /**
     * Saves the board state in the background.
     */
    public void saveBoardStateAsync(int playerId, int stageNum, int levelNum,
                                    Board board, int score, int moves, int remainingTime,
                                    Goal goal, int combo) {
        // Deep copy objects to avoid concurrent modification in the background thread
        Board boardCopy = new Board(board);
        Goal goalCopy = new Goal(goal);
        saveExecutor.submit(() -> {
            progressDAO.saveBoardState(playerId, stageNum, levelNum, boardCopy, score, moves, remainingTime, goalCopy, combo);
        });
    }

    /**
     * Clears the board state in the background.
     */
    public void clearBoardStateAsync(int playerId) {
        saveExecutor.submit(() -> {
            progressDAO.clearBoardState(playerId);
        });
    }

    /**
     * Waits for all pending save tasks to complete during shutdown.
     */
    public void shutdownExecutor() {
        saveExecutor.shutdown();
        try {
            saveExecutor.awaitTermination(3, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static synchronized ScreenManager getInstance() {
        if (instance == null) instance = new ScreenManager();
        return instance;
    }

    // ─── Navigation ───────────────────────────────────────────────────────────

    public void navigate(Screen target) {
        SwingUtilities.invokeLater(() -> {
            if (target != currentScreen) {
                previousScreen = currentScreen;
                currentScreen = target;
            }
            JPanel screen = getOrCreate(target);
            if (screen instanceof Refreshable) ((Refreshable) screen).onShow();
            frame.showScreen(target.name());
        });
    }

    private JPanel getOrCreate(Screen target) {
        return screens.computeIfAbsent(target, t -> {
            JPanel screen = createScreen(t);
            frame.addScreen(t.name(), screen);
            return screen;
        });
    }

    private JPanel createScreen(Screen target) {
        return switch (target) {
            case SPLASH       -> new SplashScreen();
            case PLAYER_SETUP -> new PlayerSetupScreen();
            case ONBOARDING   -> new OnboardingScreen();
            case MAIN_MENU    -> new MainMenuScreen();
            case STAGE_SELECT -> new StageSelectionScreen();
            case LEVEL_SELECT -> new LevelSelectionScreen();
            case GAMEPLAY     -> new GameplayScreen();
            case LEADERBOARD  -> new LeaderboardScreen();
            case PROFILE      -> new ProfileScreen();
            case ACHIEVEMENTS -> new AchievementsScreen();
            case STATISTICS   -> new StatisticsScreen();
            case SETTINGS     -> new SettingsScreen();
            case GRAND_FINALE -> new GrandFinaleScreen();
        };
    }

    /**
     * Replaces a screen (e.g., after player setup completes).
     */
    public void replaceScreen(Screen target) {
        JPanel oldScreen = screens.remove(target);
        if (oldScreen != null) {
            frame.removeScreen(oldScreen);
        }
        JPanel screen = createScreen(target);
        screens.put(target, screen);
        frame.addScreen(target.name(), screen);
    }

    /** Convenience: navigate to LEVEL_SELECT for a specific stage. */
    public void navigateToLevelSelect(int stageNum) {
        this.selectedStage = stageNum;
        navigate(Screen.LEVEL_SELECT);
    }

    /** Convenience: navigate to GAMEPLAY for a specific level. */
    public void navigateToGameplay(int stageNum, int levelNum) {
        this.selectedStage = stageNum;
        this.selectedLevel = levelNum;
        // Always recreate gameplay screen for fresh state
        JPanel oldScreen = screens.remove(Screen.GAMEPLAY);
        if (oldScreen != null) {
            frame.removeScreen(oldScreen);
        }
        navigate(Screen.GAMEPLAY);
    }

    // ─── Progress management ──────────────────────────────────────────────────

    public void loadProgress() {
        Player player = frame.getCurrentPlayer();
        if (player != null && player.getId() > 0) {
            progressStars = progressDAO.loadAllProgress(player.getId());
        }
    }

    public void recordLevelComplete(int stageNum, int levelNum, boolean completed,
                                    int stars, int score, int timeSeconds, int moves, int hintsUsed, int undosUsed) {
        Player player = frame.getCurrentPlayer();
        if (player == null) return;

        progressDAO.saveLevelProgress(player.getId(), stageNum, levelNum,
            completed, stars, score, timeSeconds, moves);

        // Update cached progress
        if (completed && stars > progressStars[stageNum][levelNum]) {
            progressStars[stageNum][levelNum] = stars;
        }

        // Update player stats
        if (completed) {
            player.addScore(score);
            player.addStars(stars);
            player.incrementMerges();
            if (progressStars[stageNum][levelNum] > 0) {
                player.incrementLevelsCompleted();
            }
            // Unlock next level
            int nextStage = stageNum, nextLevel = levelNum + 1;
            if (nextLevel > 5) { nextStage++; nextLevel = 1; }
            if (nextStage <= 10) {
                player.setCurrentStage(nextStage);
                player.setCurrentLevel(nextLevel);
            }
            playerDAO.savePlayer(player);

            // Check achievements
            com.mergemanor.engine.AchievementManager.getInstance()
                .checkCompletionAchievements(player, stageNum, levelNum, stars, timeSeconds, hintsUsed, undosUsed, progressStars);
        }

        // Leaderboard entry
        if (completed) {
            LeaderboardEntry entry = new LeaderboardEntry(
                player.getId(), player.getName(), stageNum, levelNum,
                timeSeconds, score, moves, stars);
            leaderboardDAO.insertEntry(entry);
        }
    }

    /** Returns stars earned for a specific level (0 if not completed). */
    public int getStars(int stageNum, int levelNum) {
        if (stageNum < 1 || stageNum > 10 || levelNum < 1 || levelNum > 5) return 0;
        return progressStars[stageNum][levelNum];
    }

    /**
     * Returns true if a level is unlocked.
     * L1-1 is always unlocked. Each level unlocks the next.
     */
    public boolean isLevelUnlocked(int stageNum, int levelNum) {
        if (stageNum == 1 && levelNum == 1) return true;
        if (levelNum == 1) {
            // First level of stage unlocks when all 5 levels of previous stage are completed
            for (int l = 1; l <= 5; l++) {
                if (progressStars[stageNum - 1][l] == 0) return false;
            }
            return true;
        }
        return progressStars[stageNum][levelNum - 1] > 0;
    }

    // ─── Getters and Setters ──────────────────────────────────────────────────

    public int getSelectedStage()              { return selectedStage; }
    public void setSelectedStage(int stage)    { this.selectedStage = stage; }
    public int getSelectedLevel()              { return selectedLevel; }
    public void setSelectedLevel(int level)    { this.selectedLevel = level; }
    public PlayerDAO getPlayerDAO()            { return playerDAO; }
    public LevelProgressDAO getProgressDAO()   { return progressDAO; }
    public LeaderboardDAO getLeaderboardDAO()  { return leaderboardDAO; }
    public AchievementDAO getAchievementDAO()  { return achievementDAO; }
    public LevelConfigurator getConfigurator() { return configurator; }
    public int[][] getProgressStars()          { return progressStars; }
    public MainFrame getFrame()                { return frame; }

    /** Interface for screens that want to refresh when navigated to. */
    public interface Refreshable {
        void onShow();
    }
}
