package com.mergemanor.db;

import com.mergemanor.model.Achievement;

import java.sql.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * DAO for the 'achievements' table.
 */
public class AchievementDAO {

    private static final Logger LOG = Logger.getLogger(AchievementDAO.class.getName());
    private final DatabaseManager dbManager;

    public AchievementDAO() {
        this.dbManager = DatabaseManager.getInstance();
    }

    /**
     * Initializes achievement rows for a new player.
     */
    public void initAchievements(int playerId) {
        if (!dbManager.isAvailable() || playerId <= 0) return;

        Achievement[] all = Achievement.createAll();
        String sql = dbManager.isSQLite()
            ? "INSERT OR IGNORE INTO achievements (player_id, achievement_key, max_progress) VALUES (?, ?, ?)"
            : "INSERT IGNORE INTO achievements (player_id, achievement_key, max_progress) VALUES (?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Achievement a : all) {
                ps.setInt(1, playerId);
                ps.setString(2, a.getKey());
                ps.setInt(3, a.getMaxProgress());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to init achievements", e);
        }
    }

    /**
     * Loads all achievements for a player.
     */
    public List<Achievement> loadAchievements(int playerId) {
        // Start with defaults
        Achievement[] defaults = Achievement.createAll();
        Map<String, Achievement> byKey = new LinkedHashMap<>();
        for (Achievement a : defaults) byKey.put(a.getKey(), a);

        if (!dbManager.isAvailable() || playerId <= 0) {
            return new ArrayList<>(byKey.values());
        }

        String sql = "SELECT * FROM achievements WHERE player_id=?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String key = rs.getString("achievement_key");
                    Achievement a = byKey.get(key);
                    if (a != null) {
                        a.setProgress(rs.getInt("progress"));
                        a.setUnlocked(rs.getBoolean("unlocked"));
                        Timestamp ts = rs.getTimestamp("unlocked_at");
                        if (ts != null) a.setUnlockedAt(ts.toLocalDateTime());
                    }
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to load achievements", e);
        }
        return new ArrayList<>(byKey.values());
    }

    /**
     * Updates a single achievement's progress and unlock status.
     */
    public void saveAchievement(int playerId, Achievement achievement) {
        if (!dbManager.isAvailable() || playerId <= 0) return;

        String sql;
        if (dbManager.isSQLite()) {
            sql = "INSERT INTO achievements (player_id, achievement_key, unlocked, progress, max_progress, unlocked_at) " +
                  "VALUES (?, ?, ?, ?, ?, ?) " +
                  "ON CONFLICT(player_id, achievement_key) DO UPDATE SET unlocked=excluded.unlocked, progress=excluded.progress, max_progress=excluded.max_progress, unlocked_at=excluded.unlocked_at";
        } else {
            sql = "INSERT INTO achievements (player_id, achievement_key, unlocked, progress, max_progress, unlocked_at) " +
                  "VALUES (?, ?, ?, ?, ?, ?) " +
                  "ON DUPLICATE KEY UPDATE unlocked=VALUES(unlocked), progress=VALUES(progress), max_progress=VALUES(max_progress), unlocked_at=VALUES(unlocked_at)";
        }
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            ps.setString(2, achievement.getKey());
            ps.setBoolean(3, achievement.isUnlocked());
            ps.setInt(4, achievement.getProgress());
            ps.setInt(5, achievement.getMaxProgress());
            ps.setTimestamp(6, achievement.getUnlockedAt() != null
                ? Timestamp.valueOf(achievement.getUnlockedAt()) : null);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to save achievement " + achievement.getKey(), e);
        }
    }
}
