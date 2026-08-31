package com.mergemanor.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Complete configuration for a single level.
 * Each of the 50 levels has its own LevelConfig.
 */
public class LevelConfig {

    private final int stageNum;
    private final int levelNum;     // 1-5 within a stage
    private final int globalLevel;  // 1-50 globally

    // ── Board starting layout ─────────────────────────────────────────────────
    /** List of (itemId) strings to place on the board at start. */
    private final List<String> startingItemIds;
    /** Specific positions [row,col] for starting items; null = random open cell. */
    private final List<int[]> startingPositions;

    // ── Goal ──────────────────────────────────────────────────────────────────
    private final Goal goal;

    // ── Limits ───────────────────────────────────────────────────────────────
    /** Countdown timer in seconds. Must be > 0. */
    private final int timeLimitSeconds;
    /** Optional move limit. 0 = unlimited. */
    private final int moveLimit;

    // ── Scoring thresholds for stars ─────────────────────────────────────────
    /** Seconds remaining needed to earn the time-bonus star. */
    private final int timeBonusThreshold;
    /** Maximum moves to earn the efficiency star. */
    private final int moveEfficiencyThreshold;

    // ── Difficulty label ─────────────────────────────────────────────────────
    private final String difficulty;   // "Easy", "Medium", "Hard", "Expert"

    public LevelConfig(int stageNum, int levelNum, int globalLevel,
                       List<String> startingItemIds, List<int[]> startingPositions,
                       Goal goal, int timeLimitSeconds, int moveLimit,
                       int timeBonusThreshold, int moveEfficiencyThreshold,
                       String difficulty) {
        this.stageNum = stageNum;
        this.levelNum = levelNum;
        this.globalLevel = globalLevel;
        this.startingItemIds = Collections.unmodifiableList(new ArrayList<>(startingItemIds));
        this.startingPositions = startingPositions != null
                ? Collections.unmodifiableList(new ArrayList<>(startingPositions)) : null;
        this.goal = goal;
        this.timeLimitSeconds = timeLimitSeconds;
        this.moveLimit = moveLimit;
        this.timeBonusThreshold = timeBonusThreshold;
        this.moveEfficiencyThreshold = moveEfficiencyThreshold;
        this.difficulty = difficulty;
    }

    // ─── Getters ─────────────────────────────────────────────────────────────
    public int getStageNum()                  { return stageNum; }
    public int getLevelNum()                  { return levelNum; }
    public int getGlobalLevel()               { return globalLevel; }
    public List<String> getStartingItemIds()  { return startingItemIds; }
    public List<int[]> getStartingPositions() { return startingPositions; }
    public Goal getGoal()                     { return goal; }
    public int getTimeLimitSeconds()          { return timeLimitSeconds; }
    public int getMoveLimit()                 { return moveLimit; }
    public int getTimeBonusThreshold()        { return timeBonusThreshold; }
    public int getMoveEfficiencyThreshold()   { return moveEfficiencyThreshold; }
    public String getDifficulty()             { return difficulty; }

    @Override
    public String toString() {
        return String.format("Level{Stage%d-L%d [%s] time=%ds}", stageNum, levelNum, difficulty, timeLimitSeconds);
    }
}
