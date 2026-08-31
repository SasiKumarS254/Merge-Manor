package com.mergemanor.model;

import java.util.Objects;

/**
 * Represents a single cell on the 7×7 game board.
 * A cell knows its position (row, col) and optionally holds an Item.
 * Cells are mutable — items are placed and removed during gameplay.
 */
public class BoardCell {

    private final int row;
    private final int col;
    private final String cellId;   // e.g. "R2C4"
    private Item item;             // null = empty

    public BoardCell(int row, int col) {
        if (row < 0 || col < 0) throw new IllegalArgumentException("Row/col must be non-negative");
        this.row = row;
        this.col = col;
        this.cellId = "R" + row + "C" + col;
        this.item = null;
    }

    /** Copy constructor for GameState snapshots. */
    public BoardCell(BoardCell source) {
        this.row    = source.row;
        this.col    = source.col;
        this.cellId = source.cellId;
        this.item   = source.item;   // Item is immutable — reference copy is safe
    }

    // ─── Item access ─────────────────────────────────────────────────────────

    public boolean isEmpty()     { return item == null; }
    public boolean isOccupied()  { return item != null; }

    public Item getItem()        { return item; }

    public void setItem(Item item) {
        this.item = item;
    }

    public void clearItem() {
        this.item = null;
    }

    // ─── Position ────────────────────────────────────────────────────────────

    public int getRow()      { return row; }
    public int getCol()      { return col; }
    public String getCellId(){ return cellId; }

    // ─── Equality ────────────────────────────────────────────────────────────

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BoardCell)) return false;
        BoardCell that = (BoardCell) o;
        return row == that.row && col == that.col;
    }

    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }

    @Override
    public String toString() {
        return "Cell[" + cellId + "]=" + (item != null ? item.getName() : "empty");
    }
}
