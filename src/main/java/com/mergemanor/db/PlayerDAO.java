package com.mergemanor.db;

import com.mergemanor.model.Player;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for the 'players' table.
 * Uses PreparedStatement throughout.
 */
public class PlayerDAO {

    private static final Logger LOG = Logger.getLogger(PlayerDAO.class.getName());
    private final DatabaseManager dbManager;

    public PlayerDAO() {
        this.dbManager = DatabaseManager.getInstance();
    }

    /**
     * Creates a new player record and returns the player with the assigned ID.
     */
    public Player createPlayer(String name, int avatarIndex) {
        if (!dbManager.isAvailable()) return createOfflinePlayer(name, avatarIndex);

        String sql = "INSERT INTO players (name, avatar_index, current_stage, current_level) VALUES (?, ?, 1, 1)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name);
            ps.setInt(2, avatarIndex);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    Player player = new Player();
                    player.setId(rs.getInt(1));
                    player.setName(name);
                    player.setAvatarIndex(avatarIndex);

                    // Initialize settings row
                    initSettings(conn, player.getId());
                    return player;
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to create player in DB — using offline player", e);
        }
        return createOfflinePlayer(name, avatarIndex);
    }

    private void initSettings(Connection conn, int playerId) throws SQLException {
        String sql = dbManager.isSQLite()
            ? "INSERT OR IGNORE INTO settings (player_id) VALUES (?)"
            : "INSERT IGNORE INTO settings (player_id) VALUES (?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            ps.executeUpdate();
        }
    }

    /**
     * Loads the first player found (single-player game).
     */
    public Player loadFirstPlayer() {
        if (!dbManager.isAvailable()) return null;

        String sql = "SELECT * FROM players ORDER BY id LIMIT 1";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return mapPlayer(rs);
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to load player", e);
        }
        return null;
    }

    /**
     * Loads a player by their exact name.
     */
    public Player loadPlayerByName(String name) {
        if (!dbManager.isAvailable()) return null;

        String sql = "SELECT * FROM players WHERE name = ? LIMIT 1";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapPlayer(rs);
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to load player by name", e);
        }
        return null;
    }

    /**
     * Persists updated player statistics.
     */
    public void savePlayer(Player player) {
        if (!dbManager.isAvailable() || player.getId() == 0) return;

        String sql = "UPDATE players SET name=?, avatar_index=?, total_score=?, total_stars=?, " +
                     "total_merges=?, current_stage=?, current_level=?, levels_completed=?, " +
                     "best_completion_time=? WHERE id=?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, player.getName());
            ps.setInt(2, player.getAvatarIndex());
            ps.setLong(3, player.getTotalScore());
            ps.setInt(4, player.getTotalStars());
            ps.setInt(5, player.getTotalMerges());
            ps.setInt(6, player.getCurrentStage());
            ps.setInt(7, player.getCurrentLevel());
            ps.setInt(8, player.getLevelsCompleted());
            ps.setInt(9, player.getBestCompletionTime());
            ps.setInt(10, player.getId());
            ps.executeUpdate();

        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to save player", e);
        }
    }

    /**
     * Deletes all player data (for reset-progress).
     */
    public void deletePlayer(int playerId) {
        if (!dbManager.isAvailable()) return;

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM players WHERE id=?")) {
            ps.setInt(1, playerId);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to delete player", e);
        }
    }

    /**
     * Retrieves players ranked by total cumulative score (total points).
     */
    public List<Player> getPlayersRankedByTotalScore(int limit) {
        List<Player> results = new ArrayList<>();
        if (!dbManager.isAvailable()) return results;

        String sql = "SELECT * FROM players ORDER BY total_score DESC, total_stars DESC, id ASC LIMIT ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapPlayer(rs));
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to load players ranked by total score", e);
        }
        return results;
    }

    private Player mapPlayer(ResultSet rs) throws SQLException {
        Player p = new Player();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setAvatarIndex(rs.getInt("avatar_index"));
        p.setTotalScore(rs.getLong("total_score"));
        p.setTotalStars(rs.getInt("total_stars"));
        p.setTotalMerges(rs.getInt("total_merges"));
        p.setCurrentStage(rs.getInt("current_stage"));
        p.setCurrentLevel(rs.getInt("current_level"));
        p.setLevelsCompleted(rs.getInt("levels_completed"));
        p.setBestCompletionTime(rs.getInt("best_completion_time"));
        return p;
    }

    private Player createOfflinePlayer(String name, int avatarIndex) {
        Player p = new Player();
        p.setId(-1);
        p.setName(name);
        p.setAvatarIndex(avatarIndex);
        return p;
    }
}
