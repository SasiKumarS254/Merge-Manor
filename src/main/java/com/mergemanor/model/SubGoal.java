package com.mergemanor.model;

import java.util.Objects;

/**
 * A single goal sub-task. A level can have one or more SubGoals.
 * Progress is tracked independently for each SubGoal.
 *
 * Example: "Create 2× Branch" → targetItem=Branch, requiredQty=2, currentQty=0
 */
public class SubGoal {

    private final Item targetItem;
    private final int  requiredQty;
    private int        currentQty;
    private boolean    completed;

    public SubGoal(Item targetItem, int requiredQty) {
        this.targetItem  = Objects.requireNonNull(targetItem);
        if (requiredQty < 1) throw new IllegalArgumentException("Required qty must be >= 1");
        this.requiredQty = requiredQty;
        this.currentQty  = 0;
        this.completed   = false;
    }

    /** Copy constructor for snapshot/undo. */
    public SubGoal(SubGoal source) {
        this.targetItem  = source.targetItem;
        this.requiredQty = source.requiredQty;
        this.currentQty  = source.currentQty;
        this.completed   = source.completed;
    }

    /** Called after a successful merge produces an item matching the target. */
    public void recordProgress() {
        if (!completed) {
            currentQty++;
            if (currentQty >= requiredQty) {
                completed = true;
            }
        }
    }

    /** Reset for retry. */
    public void reset() {
        currentQty = 0;
        completed = false;
    }

    public Item getTargetItem()  { return targetItem; }
    public int getRequiredQty()  { return requiredQty; }
    public int getCurrentQty()   { return currentQty; }
    public boolean isCompleted() { return completed; }
    public void setCurrentQty(int qty) {
        this.currentQty = qty;
        this.completed = (qty >= requiredQty);
    }

    /** Returns e.g. "2/2 Branch" */
    public String getProgressText() {
        return currentQty + "/" + requiredQty + " " + targetItem.getName();
    }

    @Override
    public String toString() {
        return "SubGoal{" + targetItem.getName() + " " + currentQty + "/" + requiredQty + "}";
    }
}
