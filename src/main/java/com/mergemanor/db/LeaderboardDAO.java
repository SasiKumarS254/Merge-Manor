package com.mergemanor.db;

import com.mergemanor.model.LeaderboardEntry;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * DAO for the 'leaderboard' table.
 * Ranking: 1) fastest time ASC, 2) score DESC, 3) moves ASC.
 */
public class LeaderboardDAO {

    private static final Logger LOG = Logger.getLogger(LeaderboardDAO.class.getName());
    private final DatabaseManager dbManager;

    public LeaderboardDAO() {
        this.dbManager = DatabaseManager.getInstance();
    }

    /**
     * Inserts a new leaderboard entry after level completion.
     */
    public void insertEntry(LeaderboardEntry entry) {
        if (!dbManager.isAvailable()) return;

        String sql = "INSERT INTO leaderboard (player_id, player_name, stage_num, level_num, " +
                     "completion_time, score, moves, stars) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, entry.getPlayerId());
            ps.setString(2, entry.getPlayerName());
            ps.setInt(3, entry.getStageNum());
            ps.setInt(4, entry.getLevelNum());
            ps.setInt(5, entry.getCompletionTime());
            ps.setInt(6, entry.getScore());
            ps.setInt(7, entry.getMoves());
            ps.setInt(8, entry.getStars());
            ps.executeUpdate();

        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to insert leaderboard entry", e);
        }
    }

    /**
     * Returns top N entries globally, sorted by time ASC, score DESC, moves ASC.
     */
    public List<LeaderboardEntry> getTopEntries(int limit) {
        return queryEntries(null, null, null, limit, "All-Time");
    }

    /**
     * Returns top N entries for a specific stage+level.
     */
    public List<LeaderboardEntry> getEntriesForLevel(int stageNum, int levelNum, int limit) {
        return queryEntries(stageNum, levelNum, null, limit, "All-Time");
    }

    /**
     * Returns today's top entries.
     */
    public List<LeaderboardEntry> getTodayEntries(int limit) {
        return queryEntries(null, null, null, limit, "Today");
    }

    /**
     * Returns filtered entries for a specific stage/level and today/overall filter.
     */
    public List<LeaderboardEntry> getFilteredEntries(Integer stageNum, Integer levelNum, String filterType, int limit) {
        return queryEntries(stageNum, levelNum, null, limit, filterType);
    }

    /**
     * Returns cumulative score rankings of players for runs completed today.
     */
    public List<LeaderboardEntry> getTodayCumulativeRankings(int limit) {
        List<LeaderboardEntry> results = new ArrayList<>();
        if (!dbManager.isAvailable()) return results;

        String dateFilter = dbManager.isSQLite()
            ? "DATE(completed_at) = DATE('now', 'localtime')"
            : "DATE(completed_at) = CURDATE()";

        String sql = "SELECT player_id, player_name, SUM(score) as total_score, SUM(stars) as total_stars, SUM(moves) as total_moves " +
                     "FROM leaderboard WHERE " + dateFilter + " " +
                     "GROUP BY player_id, player_name ORDER BY total_score DESC LIMIT ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LeaderboardEntry le = new LeaderboardEntry();
                    le.setPlayerId(rs.getInt("player_id"));
                    le.setPlayerName(rs.getString("player_name"));
                    le.setScore(rs.getInt("total_score"));
                    le.setStars(rs.getInt("total_stars"));
                    le.setMoves(rs.getInt("total_moves"));
                    le.setCompletionTime(-1); // indicator for cumulative ranking
                    results.add(le);
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to load today's cumulative rankings", e);
        }
        return results;
    }

    /**
     * Returns cumulative score rankings of players for runs completed this week.
     */
    public List<LeaderboardEntry> getWeeklyCumulativeRankings(int limit) {
        List<LeaderboardEntry> results = new ArrayList<>();
        if (!dbManager.isAvailable()) return results;

        String dateFilter = dbManager.isSQLite()
            ? "completed_at >= date('now', '-7 days', 'localtime')"
            : "completed_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)";

        String sql = "SELECT player_id, player_name, SUM(score) as total_score, SUM(stars) as total_stars, SUM(moves) as total_moves " +
                     "FROM leaderboard WHERE " + dateFilter + " " +
                     "GROUP BY player_id, player_name ORDER BY total_score DESC LIMIT ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LeaderboardEntry le = new LeaderboardEntry();
                    le.setPlayerId(rs.getInt("player_id"));
                    le.setPlayerName(rs.getString("player_name"));
                    le.setScore(rs.getInt("total_score"));
                    le.setStars(rs.getInt("total_stars"));
                    le.setMoves(rs.getInt("total_moves"));
                    le.setCompletionTime(-1); // indicator for cumulative ranking
                    results.add(le);
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to load weekly cumulative rankings", e);
        }
        return results;
    }

    /**
     * Returns this player's rank on a specific level.
     */
    public int getPlayerRankOnLevel(int playerId, int stageNum, int levelNum) {
        if (!dbManager.isAvailable()) return -1;

        // Get player's best time on this level
        String bestTimeSql = "SELECT MIN(completion_time) FROM leaderboard WHERE player_id=? AND stage_num=? AND level_num=?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(bestTimeSql)) {
            ps.setInt(1, playerId); ps.setInt(2, stageNum); ps.setInt(3, levelNum);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getObject(1) != null) {
                    int bestTime = rs.getInt(1);
                    // Count entries faster than this player
                    String rankSql = "SELECT COUNT(*) FROM leaderboard WHERE stage_num=? AND level_num=? AND completion_time < ?";
                    try (PreparedStatement ps2 = conn.prepareStatement(rankSql)) {
                        ps2.setInt(1, stageNum); ps2.setInt(2, levelNum); ps2.setInt(3, bestTime);
                        try (ResultSet rs2 = ps2.executeQuery()) {
                            if (rs2.next()) return rs2.getInt(1) + 1;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to get player rank", e);
        }
        return -1;
    }

    private List<LeaderboardEntry> queryEntries(Integer stageNum, Integer levelNum,
                                                Integer playerId, int limit, String filterType) {
        List<LeaderboardEntry> results = new ArrayList<>();
        if (!dbManager.isAvailable()) return results;

        StringBuilder sql = new StringBuilder(
            "SELECT * FROM leaderboard WHERE 1=1");
        if (stageNum != null) sql.append(" AND stage_num=").append(stageNum);
        if (levelNum  != null) sql.append(" AND level_num=").append(levelNum);
        if (playerId  != null) sql.append(" AND player_id=").append(playerId);
        if ("Today".equals(filterType)) {
            if (dbManager.isSQLite()) {
                sql.append(" AND DATE(completed_at) = DATE('now', 'localtime')");
            } else {
                sql.append(" AND DATE(completed_at) = CURDATE()");
            }
        } else if ("Weekly".equals(filterType)) {
            if (dbManager.isSQLite()) {
                sql.append(" AND completed_at >= date('now', '-7 days', 'localtime')");
            } else {
                sql.append(" AND completed_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)");
            }
        }
        if (stageNum != null) {
            sql.append(" ORDER BY score DESC, completion_time ASC, moves ASC LIMIT ").append(limit);
        } else {
            sql.append(" ORDER BY completion_time ASC, score DESC, moves ASC LIMIT ").append(limit);
        }

        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString());
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                results.add(mapEntry(rs));
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Failed to query leaderboard", e);
        }
        return results;
    }

    private LeaderboardEntry mapEntry(ResultSet rs) throws SQLException {
        LeaderboardEntry e = new LeaderboardEntry();
        e.setId(rs.getInt("id"));
        e.setPlayerId(rs.getInt("player_id"));
        e.setPlayerName(rs.getString("player_name"));
        e.setStageNum(rs.getInt("stage_num"));
        e.setLevelNum(rs.getInt("level_num"));
        e.setCompletionTime(rs.getInt("completion_time"));
        e.setScore(rs.getInt("score"));
        e.setMoves(rs.getInt("moves"));
        e.setStars(rs.getInt("stars"));
        Timestamp ts = rs.getTimestamp("completed_at");
        if (ts != null) e.setCompletedAt(ts.toLocalDateTime());
        return e;
    }
}
