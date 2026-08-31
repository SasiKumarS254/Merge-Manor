package com.mergemanor.engine;

import com.mergemanor.model.*;

import java.util.*;

/**
 * BoardManager orchestrates board-level operations:
 *   - Placing initial items for a level
 *   - Tracking selected cell (for click-to-merge interaction)
 *   - Delegating merge attempts to MergeEngine
 *   - Managing undo history (Deque of GameState snapshots)
 *   - Detecting board-full / no-valid-merge conditions
 *
 * The GUI calls BoardManager and reads MergeEngine.MergeResult —
 * it never implements game rules directly.
 */
public class BoardManager {

    private static final int MAX_UNDO_HISTORY = 20;

    private final Board        board;
    private final MergeEngine  mergeEngine;
    private final GoalTracker  goalTracker;
    private final ScoreEngine  scoreEngine;
    private final ItemRegistry registry;

    /** Undo history — newest snapshot is at the front (Deque used as Stack). */
    private final Deque<GameState> undoHistory = new ArrayDeque<>();

    /** The currently selected cell for click-to-merge. null = nothing selected. */
    private BoardCell selectedCell = null;

    public BoardManager(Board board, MergeEngine mergeEngine,
                        GoalTracker goalTracker, ScoreEngine scoreEngine) {
        this.board       = board;
        this.mergeEngine = mergeEngine;
        this.goalTracker = goalTracker;
        this.scoreEngine = scoreEngine;
        this.registry    = ItemRegistry.getInstance();
    }

    // ─── Board setup ─────────────────────────────────────────────────────────

    /**
     * Places items on the board according to a LevelConfig.
     * Clears any previous state first.
     */
    public void initializeBoard(LevelConfig config) {
        board.clearAll();
        undoHistory.clear();
        selectedCell = null;

        List<String>  ids       = config.getStartingItemIds();
        List<int[]>   positions = config.getStartingPositions();

        if (positions != null && positions.size() == ids.size()) {
            // Specific positions
            for (int i = 0; i < ids.size(); i++) {
                Item item = registry.getById(ids.get(i));
                if (item == null) continue;
                int[] pos = positions.get(i);
                if (board.isInBounds(pos[0], pos[1])) {
                    board.setItem(pos[0], pos[1], item);
                }
            }
        } else {
            // Scatter randomly on empty cells
            List<BoardCell> emptyCells = new ArrayList<>(board.getEmptyCells());
            Collections.shuffle(emptyCells);
            int idx = 0;
            for (String id : ids) {
                if (idx >= emptyCells.size()) break;
                Item item = registry.getById(id);
                if (item == null) continue;
                BoardCell cell = emptyCells.get(idx++);
                board.setItem(cell.getRow(), cell.getCol(), item);
            }
        }
        goalTracker.updateGoalProgressFromBoard(board);
    }

    /**
     * Spawns up to 3 Tier 1 items on random empty cells of the board.
     * Uses the families present in the LevelConfig configuration.
     * Consumes 1 move and saves an undo snapshot.
     */
    public boolean spawnItems(LevelConfig config) {
        if (board.isFull()) return false;

        // 1. Gather all families present in starting items
        Set<ItemFamily> families = new HashSet<>();
        for (String id : config.getStartingItemIds()) {
            Item item = registry.getById(id);
            if (item != null) families.add(item.getFamily());
        }
        // Fallback to stage primary family if empty
        if (families.isEmpty()) {
            families.add(ItemFamily.WOOD);
        }

        List<ItemFamily> familyList = new ArrayList<>(families);
        List<BoardCell> emptyCells = new ArrayList<>(board.getEmptyCells());
        if (emptyCells.isEmpty()) return false;

        // Save undo snapshot before modifying board
        saveUndoSnapshot();

        Collections.shuffle(emptyCells);
        int spawnCount = Math.min(3, emptyCells.size());
        Random rand = new Random();
        for (int i = 0; i < spawnCount; i++) {
            BoardCell cell = emptyCells.get(i);
            ItemFamily chosenFamily = familyList.get(rand.nextInt(familyList.size()));
            Item item = registry.getById(chosenFamily.name() + "_1");
            if (item != null) {
                board.setItem(cell.getRow(), cell.getCol(), item);
            }
        }

        // Increment moves made in ScoreEngine
        scoreEngine.setMoveCount(scoreEngine.getMoveCount() + 1);
        scoreEngine.resetCombo();

        return true;
    }

    // ─── Click-to-merge interaction ──────────────────────────────────────────

    /**
     * Handles a cell click for the click-to-merge mechanic.
     * Returns a ClickResult describing what happened.
     *
     * Bug 2 fix: if the second click targets an empty cell, the selection is
     *            cancelled rather than moving the item there.
     * Bug 4 fix: this method never highlights merge targets — it only sets selectedCell.
     */
    public ClickResult handleCellClick(int row, int col) {
        BoardCell clicked = board.getCell(row, col);

        if (selectedCell == null) {
            // ─ First click ───────────────────────────────────────────────────
            if (clicked.isEmpty()) {
                return new ClickResult(ClickAction.CLICKED_EMPTY, null, null);
            }
            selectedCell = clicked;
            return new ClickResult(ClickAction.SELECTED, selectedCell, null);

        } else {
            // ─ Second click ──────────────────────────────────────────────────
            if (clicked.equals(selectedCell)) {
                // Clicked same cell again → deselect
                selectedCell = null;
                return new ClickResult(ClickAction.DESELECTED, null, null);
            }

            if (clicked.isEmpty()) {
                // Bug 2 fix: clicking empty cell cancels selection, NO relocation
                selectedCell = null;
                return new ClickResult(ClickAction.CANCELLED_EMPTY_TARGET, null, null);
            }

            // Attempt merge
            try {
                saveUndoSnapshot();
                MergeEngine.MergeResult result = mergeEngine.attemptMerge(
                    board,
                    selectedCell.getRow(), selectedCell.getCol(),
                    clicked.getRow(), clicked.getCol()
                );
                selectedCell = null;
                goalTracker.updateGoalProgressFromBoard(board);
                scoreEngine.onMergeSuccess(result.resultItem.getTier());
                return new ClickResult(ClickAction.MERGED, null, result);

            } catch (com.mergemanor.exception.InvalidMergeException e) {
                // Incompatible — cancel selection, no board change
                undoHistory.pollFirst(); // remove snapshot we just pushed
                selectedCell = null;
                return new ClickResult(ClickAction.MERGE_FAILED, null, null);
            } catch (IllegalArgumentException e) {
                // Shouldn't happen (target not empty) but handle defensively
                undoHistory.pollFirst();
                selectedCell = null;
                return new ClickResult(ClickAction.CANCELLED_EMPTY_TARGET, null, null);
            }
        }
    }

    /**
     * Handles a drag-to-merge action.
     * The result item is placed at the TARGET cell.
     *
     * Bug 2 fix: if target is empty, throw and leave board unchanged.
     */
    public MergeEngine.MergeResult handleDragMerge(int srcRow, int srcCol, int tgtRow, int tgtCol)
            throws com.mergemanor.exception.InvalidMergeException {
        selectedCell = null;

        // Bug 2 fix: reject drops onto empty cells before even calling MergeEngine
        if (board.isEmpty(tgtRow, tgtCol)) {
            throw new IllegalArgumentException(
                "Cannot drop item onto empty cell — only merge drops are allowed.");
        }

        saveUndoSnapshot();
        try {
            MergeEngine.MergeResult result = mergeEngine.attemptMerge(board, srcRow, srcCol, tgtRow, tgtCol);
            goalTracker.updateGoalProgressFromBoard(board);
            scoreEngine.onMergeSuccess(result.resultItem.getTier());
            return result;
        } catch (com.mergemanor.exception.InvalidMergeException | IllegalArgumentException e) {
            undoHistory.pollFirst(); // roll back snapshot
            throw e instanceof com.mergemanor.exception.InvalidMergeException
                ? (com.mergemanor.exception.InvalidMergeException) e
                : new com.mergemanor.exception.InvalidMergeException(e.getMessage());
        }
    }

    // ─── Undo ────────────────────────────────────────────────────────────────

    /**
     * Restores the previous state from undo history.
     * Returns the restored GameState, or null if history is empty.
     */
    public GameState undo() {
        if (undoHistory.isEmpty()) return null;
        GameState snapshot = undoHistory.pollFirst();
        // Restore board items from snapshot
        board.fromIdGrid(snapshot.getBoard().toIdGrid(), registry);
        goalTracker.restoreFromGoal(snapshot.getGoal());
        goalTracker.updateGoalProgressFromBoard(board);
        scoreEngine.restoreState(snapshot.getScore(), snapshot.getCombo());
        selectedCell = null;
        return snapshot;
    }

    public boolean canUndo() { return !undoHistory.isEmpty(); }

    private void saveUndoSnapshot() {
        GameState snapshot = new GameState(
            board,
            goalTracker.getCurrentGoal(),
            scoreEngine.getCurrentScore(),
            scoreEngine.getMoveCount(),
            scoreEngine.getCombo(),
            0   // remaining time is stored externally by GameTimer
        );
        undoHistory.addFirst(snapshot);
        if (undoHistory.size() > MAX_UNDO_HISTORY) undoHistory.pollLast();
    }

    // ─── Board state queries ─────────────────────────────────────────────────

    public boolean hasAnyValidMerge() {
        return mergeEngine.hasAnyValidMerge(board);
    }

    public boolean isBoardFull() {
        return board.isFull();
    }

    public BoardCell getSelectedCell() { return selectedCell; }

    public void clearSelection() { selectedCell = null; }

    public Board getBoard() { return board; }

    // ─── ClickResult ─────────────────────────────────────────────────────────

    public enum ClickAction {
        SELECTED,               // First click on occupied cell
        DESELECTED,             // Clicked same cell again
        CLICKED_EMPTY,          // First click on empty cell (no-op)
        CANCELLED_EMPTY_TARGET, // Second click on empty cell (Bug 2 fix)
        MERGED,                 // Successful merge
        MERGE_FAILED            // Incompatible items
    }

    public static class ClickResult {
        public final ClickAction             action;
        public final BoardCell               selectedCell;
        public final MergeEngine.MergeResult mergeResult;

        ClickResult(ClickAction action, BoardCell selectedCell, MergeEngine.MergeResult mergeResult) {
            this.action       = action;
            this.selectedCell = selectedCell;
            this.mergeResult  = mergeResult;
        }
    }
}
