package com.mergemanor.engine;

import com.mergemanor.db.AchievementDAO;
import com.mergemanor.model.Achievement;
import com.mergemanor.model.Player;

import java.util.List;
import java.util.logging.Logger;

/**
 * Manages achievement checks, progress tracking, and persistence.
 */
public class AchievementManager {

    private static final Logger LOG = Logger.getLogger(AchievementManager.class.getName());
    private static AchievementManager instance;
    private final AchievementDAO achievementDAO;

    private AchievementManager() {
        this.achievementDAO = new AchievementDAO();
    }

    public static synchronized AchievementManager getInstance() {
        if (instance == null) instance = new AchievementManager();
        return instance;
    }

    /**
     * Updates merge-related achievements.
     * Called during gameplay after a successful merge.
     */
    public void checkMergeAchievements(Player player, int currentCombo) {
        if (player == null || player.getId() <= 0) return;

        // Run in background thread to avoid blocking EDT
        new Thread(() -> {
            try {
                List<Achievement> list = achievementDAO.loadAchievements(player.getId());
                boolean changed = false;

                for (Achievement a : list) {
                    if (a.isUnlocked()) continue;

                    switch (a.getKey()) {
                        case Achievement.FIRST_MERGE -> {
                            int merges = player.getTotalMerges();
                            if (merges > a.getProgress()) {
                                a.setProgress(merges);
                                achievementDAO.saveAchievement(player.getId(), a);
                                changed = true;
                            }
                        }
                        case Achievement.MASTER_MERGER -> {
                            int merges = player.getTotalMerges();
                            if (merges > a.getProgress()) {
                                a.setProgress(merges);
                                achievementDAO.saveAchievement(player.getId(), a);
                                changed = true;
                            }
                        }
                        case Achievement.COMBO_KING -> {
                            if (currentCombo >= 8) {
                                a.setProgress(1);
                                achievementDAO.saveAchievement(player.getId(), a);
                                changed = true;
                            }
                        }
                        case Achievement.COMBO_LEGEND -> {
                            if (currentCombo >= 15) {
                                a.setProgress(1);
                                achievementDAO.saveAchievement(player.getId(), a);
                                changed = true;
                            }
                        }
                    }
                }

                if (changed) {
                    updatePlayerAchievementCount(player, list);
                }
            } catch (Exception e) {
                LOG.warning("Failed to update merge achievements: " + e.getMessage());
            }
        }, "Achievement-Merge-Update").start();
    }

    /**
     * Updates completion-related achievements.
     * Called when a level is successfully completed.
     */
    public void checkCompletionAchievements(Player player, int stageNum, int levelNum,
                                            int stars, int timeSeconds, int hintsUsed, int undosUsed,
                                            int[][] allProgressStars) {
        if (player == null || player.getId() <= 0) return;

        new Thread(() -> {
            try {
                List<Achievement> list = achievementDAO.loadAchievements(player.getId());
                boolean changed = false;

                // Calculate some helper stats
                int completedLevelsCount = 0;
                int threeStarLevelsCount = 0;
                int completedStagesCount = 0;

                for (int s = 1; s <= 10; s++) {
                    boolean stageFullyCompleted = true;
                    for (int l = 1; l <= 5; l++) {
                        int st = allProgressStars[s][l];
                        if (st > 0) {
                            completedLevelsCount++;
                            if (st == 3) threeStarLevelsCount++;
                        } else {
                            stageFullyCompleted = false;
                        }
                    }
                    if (stageFullyCompleted) {
                        completedStagesCount++;
                    }
                }

                for (Achievement a : list) {
                    boolean updated = false;

                    switch (a.getKey()) {
                        case Achievement.SPEED_RUNNER -> {
                            if (!a.isUnlocked() && timeSeconds < 20) {
                                a.setProgress(1);
                                updated = true;
                            }
                        }
                        case Achievement.THREE_STAR_CHAMP -> {
                            if (threeStarLevelsCount > a.getProgress()) {
                                a.setProgress(threeStarLevelsCount);
                                updated = true;
                            }
                        }
                        case Achievement.MANOR_EXPERT -> {
                            if (completedStagesCount > a.getProgress()) {
                                a.setProgress(completedStagesCount);
                                updated = true;
                            }
                        }
                        case Achievement.GRAND_MASTER -> {
                            if (completedLevelsCount > a.getProgress()) {
                                a.setProgress(completedLevelsCount);
                                updated = true;
                            }
                        }
                        case Achievement.PERFECT_RUN -> {
                            if (!a.isUnlocked() && stars == 3 && hintsUsed == 0) {
                                a.setProgress(a.getProgress() + 1);
                                updated = true;
                            }
                        }
                        case Achievement.HINT_FREE -> {
                            if (!a.isUnlocked() && hintsUsed == 0) {
                                a.setProgress(a.getProgress() + 1);
                                updated = true;
                            }
                        }
                        case Achievement.COMPLETE_ALL -> {
                            if (!a.isUnlocked() && stageNum == 10 && levelNum == 5) {
                                a.setProgress(1);
                                updated = true;
                            }
                        }
                        case Achievement.SCORE_TYCOON -> {
                            if (!a.isUnlocked() && player.getTotalScore() >= 1000000) {
                                a.setProgress(1);
                                updated = true;
                            }
                        }
                        case Achievement.STAGE_CONQUEROR -> {
                            if (!a.isUnlocked() && player.getCurrentStage() >= 9) {
                                a.setProgress(1);
                                updated = true;
                            }
                        }
                        case Achievement.UNDAUNTED -> {
                            if (!a.isUnlocked() && undosUsed == 0) {
                                a.setProgress(a.getProgress() + 1);
                                updated = true;
                            }
                        }
                    }

                    if (updated) {
                        achievementDAO.saveAchievement(player.getId(), a);
                        changed = true;
                    }
                }

                if (changed) {
                    updatePlayerAchievementCount(player, list);
                }
            } catch (Exception e) {
                LOG.warning("Failed to update completion achievements: " + e.getMessage());
            }
        }, "Achievement-Completion-Update").start();
    }

    private void updatePlayerAchievementCount(Player player, List<Achievement> list) {
        int unlockedCount = 0;
        for (Achievement a : list) {
            if (a.isUnlocked()) unlockedCount++;
        }
        player.setAchievementCount(unlockedCount);
    }
}
