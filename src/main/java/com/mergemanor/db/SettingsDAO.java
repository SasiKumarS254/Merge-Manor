package com.mergemanor.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * DAO for settings table.
 */
public class SettingsDAO {

    private static final Logger LOG = Logger.getLogger(SettingsDAO.class.getName());
    private final DatabaseManager dbManager;

    public SettingsDAO() {
        this.dbManager = DatabaseManager.getInstance();
    }

    /**
     * Loads a player's setting values.
     * Returns [music_enabled, sound_enabled, animations_enabled, notifications_enabled]
     */
    public boolean[] loadSettings(int playerId) {
        boolean[] settings = { true, true, true, true };
        if (!dbManager.isAvailable() || playerId <= 0) return settings;

        String sql = "SELECT music_enabled, sound_enabled, animations_enabled, notifications_enabled FROM settings WHERE player_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    settings[0] = rs.getBoolean("music_enabled");
                    settings[1] = rs.getBoolean("sound_enabled");
                    settings[2] = rs.getBoolean("animations_enabled");
                    settings[3] = rs.getBoolean("notifications_enabled");
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to load settings for player " + playerId, e);
        }
        return settings;
    }

    /**
     * Saves settings for a player.
     */
    public void saveSettings(int playerId, boolean music, boolean sound, boolean animations, boolean notifications) {
        if (!dbManager.isAvailable() || playerId <= 0) return;

        String sql;
        if (dbManager.isSQLite()) {
            sql = "INSERT INTO settings (player_id, music_enabled, sound_enabled, animations_enabled, notifications_enabled) " +
                  "VALUES (?, ?, ?, ?, ?) " +
                  "ON CONFLICT(player_id) DO UPDATE SET music_enabled = excluded.music_enabled, sound_enabled = excluded.sound_enabled, " +
                  "animations_enabled = excluded.animations_enabled, notifications_enabled = excluded.notifications_enabled";
        } else {
            sql = "INSERT INTO settings (player_id, music_enabled, sound_enabled, animations_enabled, notifications_enabled) " +
                  "VALUES (?, ?, ?, ?, ?) " +
                  "ON DUPLICATE KEY UPDATE music_enabled = VALUES(music_enabled), sound_enabled = VALUES(sound_enabled), " +
                  "animations_enabled = VALUES(animations_enabled), notifications_enabled = VALUES(notifications_enabled)";
        }
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            ps.setBoolean(2, music);
            ps.setBoolean(3, sound);
            ps.setBoolean(4, animations);
            ps.setBoolean(5, notifications);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to save settings for player " + playerId, e);
        }
    }
}
