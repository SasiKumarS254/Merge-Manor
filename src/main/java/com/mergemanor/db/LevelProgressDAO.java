package com.mergemanor.db;

import com.google.gson.Gson;
import com.mergemanor.model.*;

import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * DAO for saving/loading board state and level progress.
 */
public class LevelProgressDAO {

    private static final Logger LOG = Logger.getLogger(LevelProgressDAO.class.getName());
    private final DatabaseManager dbManager;
    private final Gson gson = new Gson();

    public LevelProgressDAO() {
        this.dbManager = DatabaseManager.getInstance();
    }

    // ─── Level progress ───────────────────────────────────────────────────────

    /**
     * Saves or updates level completion data.
     * Only updates best_score and best_time if the new values are better.
     */
    public void saveLevelProgress(int playerId, int stageNum, int levelNum,
                                  boolean completed, int stars, int score,
                                  int timeSeconds, int moves) {
        if (!dbManager.isAvailable() || playerId <= 0) return;

        String sql;
        if (dbManager.isSQLite()) {
            sql = "INSERT INTO level_progress " +
                  "(player_id, stage_num, level_num, completed, stars, best_score, best_time_seconds, best_moves, attempts) " +
                  "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1) " +
                  "ON CONFLICT(player_id, stage_num, level_num) DO UPDATE SET " +
                  "completed = completed OR excluded.completed, " +
                  "stars = CASE WHEN excluded.stars > stars THEN excluded.stars ELSE stars END, " +
                  "best_score = CASE WHEN excluded.best_score > best_score THEN excluded.best_score ELSE best_score END, " +
                  "best_time_seconds = CASE WHEN best_time_seconds=0 OR excluded.best_time_seconds < best_time_seconds " +
                  "                         THEN excluded.best_time_seconds ELSE best_time_seconds END, " +
                  "best_moves = CASE WHEN best_moves=0 OR excluded.best_moves < best_moves " +
                  "                  THEN excluded.best_moves ELSE best_moves END, " +
                  "attempts = attempts + 1";
        } else {
            sql = "INSERT INTO level_progress " +
                  "(player_id, stage_num, level_num, completed, stars, best_score, best_time_seconds, best_moves, attempts) " +
                  "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1) " +
                  "ON DUPLICATE KEY UPDATE " +
                  "completed = completed OR VALUES(completed), " +
                  "stars = GREATEST(stars, VALUES(stars)), " +
                  "best_score = GREATEST(best_score, VALUES(best_score)), " +
                  "best_time_seconds = CASE WHEN best_time_seconds=0 OR VALUES(best_time_seconds) < best_time_seconds " +
                  "                         THEN VALUES(best_time_seconds) ELSE best_time_seconds END, " +
                  "best_moves = CASE WHEN best_moves=0 OR VALUES(best_moves) < best_moves " +
                  "                  THEN VALUES(best_moves) ELSE best_moves END, " +
                  "attempts = attempts + 1";
        }

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            ps.setInt(2, stageNum);
            ps.setInt(3, levelNum);
            ps.setBoolean(4, completed);
            ps.setInt(5, stars);
            ps.setInt(6, score);
            ps.setInt(7, timeSeconds);
            ps.setInt(8, moves);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to save level progress", e);
        }
    }

    /**
     * Returns a 2D array [stageNum][levelNum] of stars (0 if not completed).
     * Indexed from 1 to 10 and 1 to 5 (0 indices unused).
     */
    public int[][] loadAllProgress(int playerId) {
        int[][] stars = new int[11][6];
        if (!dbManager.isAvailable() || playerId <= 0) return stars;

        String sql = "SELECT stage_num, level_num, stars FROM level_progress WHERE player_id=? AND completed=TRUE";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int s = rs.getInt("stage_num");
                    int l = rs.getInt("level_num");
                    stars[s][l] = rs.getInt("stars");
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to load level progress", e);
        }
        return stars;
    }

    /**
     * Returns level-specific stats for the UI (best time, score, moves, stars).
     */
    public int[] getLevelStats(int playerId, int stageNum, int levelNum) {
        // returns [stars, best_score, best_time_seconds, best_moves, attempts]
        int[] result = {0, 0, 0, 0, 0};
        if (!dbManager.isAvailable() || playerId <= 0) return result;

        String sql = "SELECT stars, best_score, best_time_seconds, best_moves, attempts " +
                     "FROM level_progress WHERE player_id=? AND stage_num=? AND level_num=?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playerId); ps.setInt(2, stageNum); ps.setInt(3, levelNum);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    result[0] = rs.getInt("stars");
                    result[1] = rs.getInt("best_score");
                    result[2] = rs.getInt("best_time_seconds");
                    result[3] = rs.getInt("best_moves");
                    result[4] = rs.getInt("attempts");
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to get level stats", e);
        }
        return result;
    }

    // ─── Board state save/load ────────────────────────────────────────────────

    /**
     * Saves the current mid-level board state for resume.
     */
    public void saveBoardState(int playerId, int stageNum, int levelNum,
                               Board board, int score, int moves, int remainingTime,
                               Goal goal, int combo) {
        if (!dbManager.isAvailable() || playerId <= 0) return;

        String boardJson = gson.toJson(board.toIdGrid());
        String goalJson  = gson.toJson(buildGoalProgressMap(goal));

        String sql;
        if (dbManager.isSQLite()) {
            sql = "INSERT INTO board_state (player_id, stage_num, level_num, board_json, score, moves, " +
                  "remaining_time, goal_progress_json, combo) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                  "ON CONFLICT(player_id) DO UPDATE SET stage_num=excluded.stage_num, level_num=excluded.level_num, " +
                  "board_json=excluded.board_json, score=excluded.score, moves=excluded.moves, " +
                  "remaining_time=excluded.remaining_time, goal_progress_json=excluded.goal_progress_json, combo=excluded.combo";
        } else {
            sql = "INSERT INTO board_state (player_id, stage_num, level_num, board_json, score, moves, " +
                  "remaining_time, goal_progress_json, combo) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                  "ON DUPLICATE KEY UPDATE stage_num=VALUES(stage_num), level_num=VALUES(level_num), " +
                  "board_json=VALUES(board_json), score=VALUES(score), moves=VALUES(moves), " +
                  "remaining_time=VALUES(remaining_time), goal_progress_json=VALUES(goal_progress_json), combo=VALUES(combo)";
        }

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playerId); ps.setInt(2, stageNum); ps.setInt(3, levelNum);
            ps.setString(4, boardJson); ps.setInt(5, score); ps.setInt(6, moves);
            ps.setInt(7, remainingTime); ps.setString(8, goalJson); ps.setInt(9, combo);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to save board state", e);
        }
    }

    /**
     * Loads a saved board state. Returns null if none found.
     */
    public SavedBoardState loadBoardState(int playerId) {
        if (!dbManager.isAvailable() || playerId <= 0) return null;

        String sql = "SELECT * FROM board_state WHERE player_id=?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    SavedBoardState state = new SavedBoardState();
                    state.stageNum = rs.getInt("stage_num");
                    state.levelNum = rs.getInt("level_num");
                    state.boardJson = rs.getString("board_json");
                    state.score = rs.getInt("score");
                    state.moves = rs.getInt("moves");
                    state.remainingTime = rs.getInt("remaining_time");
                    state.goalProgressJson = rs.getString("goal_progress_json");
                    state.combo = rs.getInt("combo");
                    return state;
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to load board state", e);
        }
        return null;
    }

    /**
     * Clears any saved board state for this player.
     */
    public void clearBoardState(int playerId) {
        if (!dbManager.isAvailable() || playerId <= 0) return;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM board_state WHERE player_id=?")) {
            ps.setInt(1, playerId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to clear board state", e);
        }
    }

    private java.util.Map<String, Integer> buildGoalProgressMap(Goal goal) {
        java.util.Map<String, Integer> map = new java.util.LinkedHashMap<>();
        for (SubGoal sg : goal.getSubGoals()) {
            map.put(sg.getTargetItem().getId(), sg.getCurrentQty());
        }
        return map;
    }

    // ─── Saved state value object ─────────────────────────────────────────────

    public static class SavedBoardState {
        public int    stageNum;
        public int    levelNum;
        public String boardJson;
        public int    score;
        public int    moves;
        public int    remainingTime;
        public String goalProgressJson;
        public int    combo;
    }
}
