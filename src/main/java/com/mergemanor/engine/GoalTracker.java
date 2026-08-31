package com.mergemanor.engine;

import com.mergemanor.model.*;

/**
 * Tracks goal progress during a level.
 * Wraps the Goal model and provides callbacks used by BoardManager.
 */
public class GoalTracker {

    private Goal currentGoal;

    public GoalTracker(Goal goal) {
        this.currentGoal = new Goal(goal); // work with a copy
    }

    /**
     * Called by BoardManager after every successful merge.
     * Updates any SubGoal that targets the created item.
     *
     * Bug 1 fix: Goal.onItemCreated correctly advances only the first
     * un-filled matching sub-goal, so 0/2 → 1/2 → 2/2 works correctly.
     */
    public void onItemCreated(Item createdItem) {
        currentGoal.onItemCreated(createdItem);
    }

    /**
     * Returns true when ALL sub-goals are complete.
     */
    public boolean isGoalComplete() {
        return currentGoal.isAllCompleted();
    }

    /**
     * Called during Undo to restore goal state from a snapshot.
     */
    public void restoreFromGoal(Goal snapshotGoal) {
        this.currentGoal = new Goal(snapshotGoal);
    }

    /**
     * Resets all sub-goal progress (for level retry).
     */
    public void reset(Goal originalGoal) {
        this.currentGoal = new Goal(originalGoal);
    }

    /**
     * Dynamically updates all sub-goal progress from the actual board state.
     * Counts the quantity of target items present on the board.
     */
    public void updateGoalProgressFromBoard(Board board) {
        if (currentGoal == null) return;
        for (SubGoal sg : currentGoal.getSubGoals()) {
            Item target = sg.getTargetItem();
            int count = 0;
            for (BoardCell cell : board.getAllCells()) {
                Item item = cell.getItem();
                if (item != null && item.getId().equals(target.getId())) {
                    count++;
                }
            }
            sg.setCurrentQty(count);
        }
    }

    /**
     * Restores sub-goal progress from a JSON serialization map of item ID -> qty.
     */
    public void restoreGoalProgress(String progressJson) {
        if (progressJson == null || progressJson.isEmpty()) return;
        try {
            com.google.gson.Gson gson = new com.google.gson.Gson();
            java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<java.util.Map<String, Integer>>(){}.getType();
            java.util.Map<String, Integer> progressMap = gson.fromJson(progressJson, type);
            if (progressMap != null) {
                for (SubGoal sg : currentGoal.getSubGoals()) {
                    String itemId = sg.getTargetItem().getId();
                    if (progressMap.containsKey(itemId)) {
                        sg.setCurrentQty(progressMap.get(itemId));
                    }
                }
            }
        } catch (Exception e) {
            java.util.logging.Logger.getLogger(GoalTracker.class.getName())
                .log(java.util.logging.Level.WARNING, "Failed to restore goal progress", e);
        }
    }

    public Goal getCurrentGoal() { return currentGoal; }
}
