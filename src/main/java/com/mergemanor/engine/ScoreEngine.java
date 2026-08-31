package com.mergemanor.engine;

/**
 * Manages score, move count, and combo multiplier.
 * Entirely separate from GUI.
 */
public class ScoreEngine {

    private int currentScore;
    private int moveCount;
    private int combo;
    private int consecutiveMerges;

    // Combo thresholds
    private static final int COMBO_THRESHOLD   = 2;  // consecutive merges needed to start combo
    private static final int MAX_COMBO         = 10;

    // Score multipliers per tier (index 0 unused)
    private static final int[] TIER_BASE_SCORE = { 0, 50, 150, 400, 1000, 2500 };

    public ScoreEngine() {
        reset();
    }

    public void reset() {
        currentScore      = 0;
        moveCount         = 0;
        combo             = 1;
        consecutiveMerges = 0;
    }

    /**
     * Called after every successful merge.
     * Updates score, combo and move count.
     *
     * @param resultTier tier of the newly created item (1-5)
     */
    public void onMergeSuccess(int resultTier) {
        moveCount++;
        consecutiveMerges++;

        // Update combo
        if (consecutiveMerges >= COMBO_THRESHOLD) {
            combo = Math.min(consecutiveMerges, MAX_COMBO);
        } else {
            combo = 1;
        }

        int baseScore = resultTier > 0 && resultTier < TIER_BASE_SCORE.length
                ? TIER_BASE_SCORE[resultTier] : 50;

        currentScore += baseScore * combo;
    }

    /**
     * Call when a non-merge action breaks the combo chain (e.g. hint used, undo).
     */
    public void resetCombo() {
        consecutiveMerges = 0;
        combo = 1;
    }

    /**
     * Adds a time/move bonus to score at level completion.
     */
    public int addCompletionBonus(int remainingTime, int moveLimit, int moveCount) {
        int timeBonus  = remainingTime * 10;
        int moveBonus  = (moveLimit > 0 && moveCount < moveLimit)
                ? (moveLimit - moveCount) * 25 : 0;
        int total = timeBonus + moveBonus;
        currentScore += total;
        return total;
    }

    /**
     * Calculates stars earned:
     * 1 star  = goal completed
     * 2 stars = + remaining time > timeBonusThreshold
     * 3 stars = + moves <= moveEfficiencyThreshold
     */
    public int calculateStars(boolean goalComplete, int remainingTime,
                               int timeBonusThreshold, int moveEfficiencyThreshold) {
        if (!goalComplete) return 0;
        int stars = 1;
        if (remainingTime >= timeBonusThreshold)    stars++;
        if (moveCount <= moveEfficiencyThreshold)   stars++;
        return stars;
    }

    // ─── Undo / restore ──────────────────────────────────────────────────────

    public void restoreState(int score, int combo) {
        this.currentScore      = score;
        this.combo             = combo;
        this.consecutiveMerges = combo; // approximate
    }

    // ─── Getters ─────────────────────────────────────────────────────────────

    public int getCurrentScore() { return currentScore; }
    public int getMoveCount()    { return moveCount; }
    public int getCombo()        { return combo; }

    public void setMoveCount(int m) { this.moveCount = m; }
    public void setScore(int s)     { this.currentScore = s; }
}
