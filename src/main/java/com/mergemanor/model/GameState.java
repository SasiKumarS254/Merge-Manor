package com.mergemanor.model;

/**
 * Complete snapshot of the active game state.
 * Used by the Undo system (stored in a Deque<GameState>).
 * Also used for save/load serialization.
 */
public class GameState {

    private final Board  board;     // deep copy
    private final Goal   goal;      // deep copy
    private final int    score;
    private final int    moves;
    private final int    combo;
    private final int    remainingTime;  // seconds

    public GameState(Board board, Goal goal, int score, int moves, int combo, int remainingTime) {
        // Deep copy board and goal to isolate snapshot from live state
        this.board         = new Board(board);
        this.goal          = new Goal(goal);
        this.score         = score;
        this.moves         = moves;
        this.combo         = combo;
        this.remainingTime = remainingTime;
    }

    // ─── Getters (immutable snapshot — no setters) ────────────────────────────

    public Board getBoard()          { return board; }
    public Goal  getGoal()           { return goal; }
    public int   getScore()          { return score; }
    public int   getMoves()          { return moves; }
    public int   getCombo()          { return combo; }
    public int   getRemainingTime()  { return remainingTime; }

    @Override
    public String toString() {
        return String.format("GameState{score=%d moves=%d combo=%d time=%ds}", score, moves, combo, remainingTime);
    }
}
