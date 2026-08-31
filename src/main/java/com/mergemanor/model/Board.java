package com.mergemanor.model;

import com.mergemanor.exception.InvalidBoardPositionException;

import java.util.*;

/**
 * The 7×7 game board backed by a 2D array of BoardCells.
 * Provides atomic cell-level operations used by BoardManager.
 * Board is NOT responsible for game rules — that belongs to MergeEngine.
 */
public class Board {

    public static final int ROWS = 7;
    public static final int COLS = 7;

    private final BoardCell[][] cells;

    public Board() {
        cells = new BoardCell[ROWS][COLS];
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                cells[r][c] = new BoardCell(r, c);
            }
        }
    }

    /** Deep-copy constructor — used for GameState snapshots (Undo support). */
    public Board(Board source) {
        cells = new BoardCell[ROWS][COLS];
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                cells[r][c] = new BoardCell(source.cells[r][c]);
            }
        }
    }

    // ─── Cell access (validated) ─────────────────────────────────────────────

    public BoardCell getCell(int row, int col) {
        validatePosition(row, col);
        return cells[row][col];
    }

    public boolean isOccupied(int row, int col) {
        validatePosition(row, col);
        return cells[row][col].isOccupied();
    }

    public boolean isEmpty(int row, int col) {
        return !isOccupied(row, col);
    }

    public Item getItem(int row, int col) {
        validatePosition(row, col);
        return cells[row][col].getItem();
    }

    public void setItem(int row, int col, Item item) {
        validatePosition(row, col);
        cells[row][col].setItem(item);
    }

    public void clearCell(int row, int col) {
        validatePosition(row, col);
        cells[row][col].clearItem();
    }

    // ─── Board queries ───────────────────────────────────────────────────────

    public boolean isInBounds(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }

    /** Returns true if every cell on the board is occupied. */
    public boolean isFull() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (cells[r][c].isEmpty()) return false;
            }
        }
        return true;
    }

    /** Returns true if at least one empty cell exists. */
    public boolean hasEmptyCell() {
        return !isFull();
    }

    /** Returns count of occupied cells. */
    public int occupiedCount() {
        int count = 0;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (cells[r][c].isOccupied()) count++;
            }
        }
        return count;
    }

    /** Returns all occupied cells as an unmodifiable list. */
    public List<BoardCell> getOccupiedCells() {
        List<BoardCell> result = new ArrayList<>();
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (cells[r][c].isOccupied()) result.add(cells[r][c]);
            }
        }
        return Collections.unmodifiableList(result);
    }

    /** Returns all empty cells. */
    public List<BoardCell> getEmptyCells() {
        List<BoardCell> result = new ArrayList<>();
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (cells[r][c].isEmpty()) result.add(cells[r][c]);
            }
        }
        return Collections.unmodifiableList(result);
    }

    /** Returns a flat list of ALL cells (including empty). */
    public List<BoardCell> getAllCells() {
        List<BoardCell> result = new ArrayList<>(ROWS * COLS);
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                result.add(cells[r][c]);
            }
        }
        return Collections.unmodifiableList(result);
    }

    /** Clears all items from the board. */
    public void clearAll() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                cells[r][c].clearItem();
            }
        }
    }

    // ─── Serialization helpers ───────────────────────────────────────────────

    /**
     * Returns a 2D array of item IDs (null for empty cells).
     * Used for JSON serialization of board state.
     */
    public String[][] toIdGrid() {
        String[][] grid = new String[ROWS][COLS];
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                Item item = cells[r][c].getItem();
                grid[r][c] = (item != null) ? item.getId() : null;
            }
        }
        return grid;
    }

    /**
     * Restores board items from a previously serialized ID grid.
     */
    public void fromIdGrid(String[][] grid, ItemRegistry registry) {
        if (grid == null) return;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (r < grid.length && c < grid[r].length && grid[r][c] != null) {
                    cells[r][c].setItem(registry.getById(grid[r][c]));
                } else {
                    cells[r][c].clearItem();
                }
            }
        }
    }

    // ─── Validation ──────────────────────────────────────────────────────────

    private void validatePosition(int row, int col) {
        if (!isInBounds(row, col)) {
            throw new InvalidBoardPositionException(
                String.format("Position (%d,%d) is out of board bounds (%dx%d)", row, col, ROWS, COLS));
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("Board[\n");
        for (int r = 0; r < ROWS; r++) {
            sb.append("  ");
            for (int c = 0; c < COLS; c++) {
                Item item = cells[r][c].getItem();
                sb.append(String.format("%-12s", item != null ? item.getName() : "[empty]"));
            }
            sb.append("\n");
        }
        return sb.append("]").toString();
    }
}
