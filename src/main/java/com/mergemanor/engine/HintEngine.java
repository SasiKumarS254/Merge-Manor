package com.mergemanor.engine;

import com.mergemanor.model.*;

import java.util.List;

/**
 * HintEngine searches the board for a valid merge pair on demand.
 *
 * Bug 4 fix: this engine is ONLY called when the player explicitly presses
 * the Hint button. It is never called automatically during normal play.
 * The GUI must NOT call this to auto-highlight matching items.
 */
public class HintEngine {

    private final MergeEngine mergeEngine;

    /** Score penalty for using a hint (configurable). */
    public static final int HINT_PENALTY = 50;

    public HintEngine(MergeEngine mergeEngine) {
        this.mergeEngine = mergeEngine;
    }

    /**
     * Finds a valid merge pair on the board.
     * Returns a HintResult containing the two cells if found, or null if no merge exists.
     *
     * Bug 4 fix: this method is only triggered by an explicit player action.
     */
    public HintResult findHint(Board board) {
        List<BoardCell> occupied = board.getOccupiedCells();
        int n = occupied.size();

        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                BoardCell a = occupied.get(i);
                BoardCell b = occupied.get(j);
                if (mergeEngine.canMerge(board, a.getRow(), a.getCol(), b.getRow(), b.getCol())) {
                    return new HintResult(a, b);
                }
            }
        }
        return null; // No valid merge exists
    }

    // ─── HintResult ──────────────────────────────────────────────────────────

    public static class HintResult {
        public final BoardCell cellA;
        public final BoardCell cellB;

        HintResult(BoardCell a, BoardCell b) {
            this.cellA = a;
            this.cellB = b;
        }
    }
}
