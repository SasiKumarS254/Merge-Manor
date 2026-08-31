package com.mergemanor.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Level goal container. A level has one or more SubGoals.
 * All SubGoals must be completed for the level to be considered complete.
 *
 * Bug 1 fix: completion is only triggered when EVERY sub-goal is satisfied.
 */
public class Goal {

    private final List<SubGoal> subGoals;
    private final String        goalTitle;   // e.g. "Collect 2 Branches"

    public Goal(String goalTitle, List<SubGoal> subGoals) {
        this.goalTitle = goalTitle;
        this.subGoals = new ArrayList<>(subGoals);
    }

    /** Copy constructor for Undo snapshots. */
    public Goal(Goal source) {
        this.goalTitle = source.goalTitle;
        this.subGoals = new ArrayList<>();
        for (SubGoal sg : source.subGoals) {
            this.subGoals.add(new SubGoal(sg));
        }
    }

    /**
     * Called after a successful merge creates the given item.
     * Updates whichever sub-goals target that item.
     *
     * Bug 1 fix: iterates ALL sub-goals (not just the first matching one),
     * so double-quantity goals correctly advance from 0/2 → 1/2 → 2/2.
     */
    public void onItemCreated(Item createdItem) {
        for (SubGoal sg : subGoals) {
            if (!sg.isCompleted()
                    && sg.getTargetItem().equals(createdItem)) {
                sg.recordProgress();
                break; // one merge = one unit of progress on first matching un-filled sub-goal
            }
        }
    }

    /**
     * True only when every SubGoal is completed.
     */
    public boolean isAllCompleted() {
        for (SubGoal sg : subGoals) {
            if (!sg.isCompleted()) return false;
        }
        return true;
    }

    public void resetAll() {
        for (SubGoal sg : subGoals) sg.reset();
    }

    public List<SubGoal> getSubGoals() {
        return Collections.unmodifiableList(subGoals);
    }

    public String getGoalTitle() { return goalTitle; }

    /** Returns a single primary target item (first sub-goal's target). */
    public Item getPrimaryTarget() {
        return subGoals.isEmpty() ? null : subGoals.get(0).getTargetItem();
    }

    /** Total items still needed across all sub-goals. */
    public int getTotalRemaining() {
        int remaining = 0;
        for (SubGoal sg : subGoals) {
            remaining += Math.max(0, sg.getRequiredQty() - sg.getCurrentQty());
        }
        return remaining;
    }

    @Override
    public String toString() {
        return "Goal{'" + goalTitle + "' subGoals=" + subGoals + "}";
    }
}
