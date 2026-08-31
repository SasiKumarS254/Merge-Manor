package com.mergemanor.db;

import java.io.IOException;
import java.io.InputStream;
import java.sql.*;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages the JDBC connection to MySQL.
 * Uses a single connection (suitable for single-player desktop app).
 * Background DB ops use SwingWorker to avoid blocking the EDT.
 */
public class DatabaseManager {

    private static final Logger LOG = Logger.getLogger(DatabaseManager.class.getName());
    private static DatabaseManager instance;

    private Connection connection;
    private String url;
    private String username;
    private String password;

    private boolean available = false;
    private boolean isSQLite = false;

    private DatabaseManager() {
        loadConfig();
        connect();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) instance = new DatabaseManager();
        return instance;
    }

    // ─── Configuration ───────────────────────────────────────────────────────

    private void loadConfig() {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            if (in == null) {
                LOG.warning("config.properties not found — using defaults.");
                url      = "jdbc:mysql://localhost:3306/merge_manor_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
                username = "root";
                password = "root";
                return;
            }
            Properties props = new Properties();
            props.load(in);
            url      = props.getProperty("db.url");
            username = props.getProperty("db.username");
            password = props.getProperty("db.password");
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Failed to load config.properties", e);
            url      = "jdbc:mysql://localhost:3306/merge_manor_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
            username = "root";
            password = "root";
        }
    }

    // ─── Connection management ────────────────────────────────────────────────

    private void connect() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(url, username, password);
            available = true;
            isSQLite = false;
            LOG.info("Database connected successfully to MySQL.");
            ensureSchema();
            // Close the initial connection used for schema creation
            connection.close();
            connection = null;
        } catch (ClassNotFoundException e) {
            LOG.log(Level.SEVERE, "MySQL JDBC driver not found — falling back to SQLite.", e);
            connectSQLite();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "MySQL Database connection failed — falling back to offline SQLite mode: " + e.getMessage());
            connectSQLite();
        }
    }

    private void connectSQLite() {
        try {
            Class.forName("org.sqlite.JDBC");
            url = "jdbc:sqlite:merge_manor.db";
            connection = DriverManager.getConnection(url);
            available = true;
            isSQLite = true;
            LOG.info("Database connected successfully to offline SQLite: " + url);
            ensureSchema();
            connection.close();
            connection = null;
        } catch (ClassNotFoundException ex) {
            LOG.log(Level.SEVERE, "SQLite JDBC driver not found.", ex);
            available = false;
            isSQLite = false;
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Failed to connect to offline SQLite database.", ex);
            available = false;
            isSQLite = false;
        }
    }

    /**
     * Returns true if the database is connected and ready.
     */
    public boolean isAvailable() { return available; }

    /**
     * Returns true if running on SQLite fallback database.
     */
    public boolean isSQLite() { return isSQLite; }

    /**
     * Gets a new independent thread-safe connection.
     */
    public Connection getConnection() throws SQLException {
        if (!available) throw new SQLException("Database is not available.");
        try {
            if (isSQLite) {
                Class.forName("org.sqlite.JDBC");
                Connection conn = DriverManager.getConnection(url);
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("PRAGMA foreign_keys = ON;");
                }
                return conn;
            } else {
                Class.forName("com.mysql.cj.jdbc.Driver");
                Connection conn = DriverManager.getConnection(url, username, password);
                if (conn == null || conn.isClosed()) {
                    throw new SQLException("Database connection is not established.");
                }
                return conn;
            }
        } catch (ClassNotFoundException e) {
            throw new SQLException("JDBC driver not found.", e);
        }
    }

    /**
     * Closes the connection manager.
     */
    public void close() {
        available = false;
    }

    // ─── Schema auto-creation ─────────────────────────────────────────────────

    /**
     * Ensures all required tables exist.
     * Safe to call multiple times (uses IF NOT EXISTS).
     */
    private void ensureSchema() {
        String[] ddl;
        if (isSQLite) {
            ddl = new String[]{
                // players
                "CREATE TABLE IF NOT EXISTS players (" +
                "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "  name VARCHAR(50) NOT NULL," +
                "  avatar_index INT DEFAULT 0," +
                "  total_score BIGINT DEFAULT 0," +
                "  total_stars INT DEFAULT 0," +
                "  total_merges INT DEFAULT 0," +
                "  current_stage INT DEFAULT 1," +
                "  current_level INT DEFAULT 1," +
                "  levels_completed INT DEFAULT 0," +
                "  best_completion_time INT DEFAULT 0," +
                "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "  last_played TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")",

                // level_progress
                "CREATE TABLE IF NOT EXISTS level_progress (" +
                "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "  player_id INT NOT NULL," +
                "  stage_num INT NOT NULL," +
                "  level_num INT NOT NULL," +
                "  completed BOOLEAN DEFAULT FALSE," +
                "  stars INT DEFAULT 0," +
                "  best_score INT DEFAULT 0," +
                "  best_time_seconds INT DEFAULT 0," +
                "  best_moves INT DEFAULT 0," +
                "  attempts INT DEFAULT 0," +
                "  FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE," +
                "  UNIQUE (player_id, stage_num, level_num)" +
                ")",

                // board_state
                "CREATE TABLE IF NOT EXISTS board_state (" +
                "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "  player_id INT NOT NULL," +
                "  stage_num INT NOT NULL," +
                "  level_num INT NOT NULL," +
                "  board_json TEXT NOT NULL," +
                "  score INT DEFAULT 0," +
                "  moves INT DEFAULT 0," +
                "  remaining_time INT DEFAULT 0," +
                "  goal_progress_json TEXT," +
                "  combo INT DEFAULT 0," +
                "  saved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "  FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE," +
                "  UNIQUE (player_id)" +
                ")",

                // leaderboard
                "CREATE TABLE IF NOT EXISTS leaderboard (" +
                "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "  player_id INT NOT NULL," +
                "  player_name VARCHAR(50) NOT NULL," +
                "  stage_num INT NOT NULL," +
                "  level_num INT NOT NULL," +
                "  completion_time INT NOT NULL," +
                "  score INT NOT NULL," +
                "  moves INT NOT NULL," +
                "  stars INT NOT NULL," +
                "  completed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "  FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE" +
                ")",

                // achievements
                "CREATE TABLE IF NOT EXISTS achievements (" +
                "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "  player_id INT NOT NULL," +
                "  achievement_key VARCHAR(50) NOT NULL," +
                "  unlocked BOOLEAN DEFAULT FALSE," +
                "  progress INT DEFAULT 0," +
                "  max_progress INT DEFAULT 1," +
                "  unlocked_at TIMESTAMP NULL," +
                "  FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE," +
                "  UNIQUE (player_id, achievement_key)" +
                ")",

                // settings
                "CREATE TABLE IF NOT EXISTS settings (" +
                "  player_id INT PRIMARY KEY," +
                "  music_enabled BOOLEAN DEFAULT TRUE," +
                "  sound_enabled BOOLEAN DEFAULT TRUE," +
                "  animations_enabled BOOLEAN DEFAULT TRUE," +
                "  notifications_enabled BOOLEAN DEFAULT TRUE," +
                "  FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE" +
                ")"
            };
        } else {
            ddl = new String[]{
                // players
                "CREATE TABLE IF NOT EXISTS players (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  name VARCHAR(50) NOT NULL," +
                "  avatar_index INT DEFAULT 0," +
                "  total_score BIGINT DEFAULT 0," +
                "  total_stars INT DEFAULT 0," +
                "  total_merges INT DEFAULT 0," +
                "  current_stage INT DEFAULT 1," +
                "  current_level INT DEFAULT 1," +
                "  levels_completed INT DEFAULT 0," +
                "  best_completion_time INT DEFAULT 0," +
                "  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "  last_played TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB",

                // level_progress
                "CREATE TABLE IF NOT EXISTS level_progress (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  player_id INT NOT NULL," +
                "  stage_num INT NOT NULL," +
                "  level_num INT NOT NULL," +
                "  completed BOOLEAN DEFAULT FALSE," +
                "  stars INT DEFAULT 0," +
                "  best_score INT DEFAULT 0," +
                "  best_time_seconds INT DEFAULT 0," +
                "  best_moves INT DEFAULT 0," +
                "  attempts INT DEFAULT 0," +
                "  FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE," +
                "  UNIQUE KEY uq_player_level (player_id, stage_num, level_num)" +
                ") ENGINE=InnoDB",

                // board_state
                "CREATE TABLE IF NOT EXISTS board_state (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  player_id INT NOT NULL," +
                "  stage_num INT NOT NULL," +
                "  level_num INT NOT NULL," +
                "  board_json TEXT NOT NULL," +
                "  score INT DEFAULT 0," +
                "  moves INT DEFAULT 0," +
                "  remaining_time INT DEFAULT 0," +
                "  goal_progress_json TEXT," +
                "  combo INT DEFAULT 0," +
                "  saved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "  FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE," +
                "  UNIQUE KEY uq_player_board (player_id)" +
                ") ENGINE=InnoDB",

                // leaderboard
                "CREATE TABLE IF NOT EXISTS leaderboard (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  player_id INT NOT NULL," +
                "  player_name VARCHAR(50) NOT NULL," +
                "  stage_num INT NOT NULL," +
                "  level_num INT NOT NULL," +
                "  completion_time INT NOT NULL," +
                "  score INT NOT NULL," +
                "  moves INT NOT NULL," +
                "  stars INT NOT NULL," +
                "  completed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "  FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE" +
                ") ENGINE=InnoDB",

                // achievements
                "CREATE TABLE IF NOT EXISTS achievements (" +
                "  id INT AUTO_INCREMENT PRIMARY KEY," +
                "  player_id INT NOT NULL," +
                "  achievement_key VARCHAR(50) NOT NULL," +
                "  unlocked BOOLEAN DEFAULT FALSE," +
                "  progress INT DEFAULT 0," +
                "  max_progress INT DEFAULT 1," +
                "  unlocked_at TIMESTAMP NULL," +
                "  FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE," +
                "  UNIQUE KEY uq_player_achievement (player_id, achievement_key)" +
                ") ENGINE=InnoDB",

                // settings
                "CREATE TABLE IF NOT EXISTS settings (" +
                "  player_id INT PRIMARY KEY," +
                "  music_enabled BOOLEAN DEFAULT TRUE," +
                "  sound_enabled BOOLEAN DEFAULT TRUE," +
                "  animations_enabled BOOLEAN DEFAULT TRUE," +
                "  notifications_enabled BOOLEAN DEFAULT TRUE," +
                "  FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE" +
                ") ENGINE=InnoDB"
            };
        }

        try (Statement stmt = connection.createStatement()) {
            for (String sql : ddl) {
                stmt.execute(sql);
            }
            LOG.info("Database schema verified/created.");
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Failed to create schema", e);
            available = false;
        }
    }
}
