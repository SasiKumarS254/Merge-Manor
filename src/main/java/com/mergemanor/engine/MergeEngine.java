package com.mergemanor.engine;

import com.mergemanor.exception.InvalidMergeException;
import com.mergemanor.model.*;

/**
 * The MergeEngine implements all merge game rules.
 * It is completely independent of Swing/GUI code.
 *
 * Rules enforced:
 *   1. Two items must have SAME family AND SAME tier to merge.
 *   2. Max-tier items cannot merge.
 *   3. Items in different families/tiers → InvalidMergeException.
 *   4. Merge result goes to the TARGET cell; SOURCE cell is cleared.
 *   5. An item can NEVER be moved to an empty cell (drop on empty = IllegalArgumentException).
 *
 * Bug 2 fix: attemptMerge throws IllegalArgumentException when target cell is empty,
 * preventing any item-relocation logic from succeeding.
 */
public class MergeEngine {

    private final ItemRegistry registry;

    public MergeEngine() {
        this.registry = ItemRegistry.getInstance();
    }

    // ─── Core merge attempt ───────────────────────────────────────────────────

    /**
     * Attempts to merge the item at (srcRow, srcCol) with the item at (tgtRow, tgtCol).
     *
     * On success: removes both items, places next-tier result at the TARGET cell,
     *             returns a MergeResult describing the outcome.
     *
     * On failure (incompatible or target empty): throws appropriate exception.
     *             The board state is NOT modified.
     *
     * @throws IllegalArgumentException if target cell is empty (Bug 2: no relocation)
     * @throws InvalidMergeException    if items are incompatible
     */
    public MergeResult attemptMerge(Board board, int srcRow, int srcCol, int tgtRow, int tgtCol)
            throws InvalidMergeException {

        // Validate same-cell merge attempt
        if (srcRow == tgtRow && srcCol == tgtCol) {
            throw new InvalidMergeException("Cannot merge an item with itself (same cell).");
        }

        Item srcItem = board.getItem(srcRow, srcCol);
        Item tgtItem = board.getItem(tgtRow, tgtCol);

        // Bug 2 fix: never allow relocation to empty cell
        if (tgtItem == null) {
            throw new IllegalArgumentException(
                "Cannot place item in empty cell — items may only move during a valid merge.");
        }

        if (srcItem == null) {
            throw new InvalidMergeException("Source cell is empty — nothing to merge.");
        }

        // Check merge compatibility
        if (!srcItem.isMergeCompatible(tgtItem)) {
            String reason;
            if (srcItem.isMaxTier()) {
                reason = srcItem.getName() + " is at maximum tier and cannot merge.";
            } else if (srcItem.getFamily() != tgtItem.getFamily()) {
                reason = "Cannot merge " + srcItem.getName() + " (" + srcItem.getFamily() +
                         ") with " + tgtItem.getName() + " (" + tgtItem.getFamily() + ") — different families.";
            } else {
                reason = "Cannot merge " + srcItem.getName() + " (tier " + srcItem.getTier() +
                         ") with " + tgtItem.getName() + " (tier " + tgtItem.getTier() + ") — different tiers.";
            }
            throw new InvalidMergeException(reason);
        }

        // Merge is valid — compute result item
        Item resultItem = registry.getNextTier(srcItem);
        if (resultItem == null) {
            throw new InvalidMergeException(srcItem.getName() + " is at maximum tier — no higher tier exists.");
        }

        // Apply to board: clear source, place result at target
        board.clearCell(srcRow, srcCol);
        board.setItem(tgtRow, tgtCol, resultItem);

        return new MergeResult(srcItem, tgtItem, resultItem, srcRow, srcCol, tgtRow, tgtCol);
    }

    // ─── Validation helpers (read-only, no board mutation) ───────────────────

    /**
     * Returns true if the two cells hold merge-compatible items.
     * Used by HintEngine and Board-full detection.
     */
    public boolean canMerge(Board board, int r1, int c1, int r2, int c2) {
        if (r1 == r2 && c1 == c2) return false;
        Item a = board.getItem(r1, c1);
        Item b = board.getItem(r2, c2);
        if (a == null || b == null) return false;
        return a.isMergeCompatible(b);
    }

    /**
     * Returns true if any valid merge pair exists anywhere on the board.
     */
    public boolean hasAnyValidMerge(Board board) {
        java.util.List<BoardCell> occupied = board.getOccupiedCells();
        int n = occupied.size();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                BoardCell a = occupied.get(i);
                BoardCell b = occupied.get(j);
                if (canMerge(board, a.getRow(), a.getCol(), b.getRow(), b.getCol())) return true;
            }
        }
        return false;
    }

    // ─── MergeResult (immutable value object) ────────────────────────────────

    public static class MergeResult {
        public final Item sourceItem;
        public final Item targetItem;
        public final Item resultItem;
        public final int  srcRow, srcCol;
        public final int  tgtRow, tgtCol;

        MergeResult(Item src, Item tgt, Item result, int sr, int sc, int tr, int tc) {
            this.sourceItem = src;
            this.targetItem = tgt;
            this.resultItem = result;
            this.srcRow = sr; this.srcCol = sc;
            this.tgtRow = tr; this.tgtCol = tc;
        }

        @Override
        public String toString() {
            return String.format("MergeResult{%s+%s→%s at(%d,%d)}", sourceItem.getName(), targetItem.getName(), resultItem.getName(), tgtRow, tgtCol);
        }
    }
}
