-- Merge Manor Database Initialization Script
-- Run this script once before starting the game for the first time.
-- Compatible with MySQL 8.x

CREATE DATABASE IF NOT EXISTS merge_manor_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE merge_manor_db;

-- Players table
CREATE TABLE IF NOT EXISTS players (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    avatar_index INT DEFAULT 0,
    total_score BIGINT DEFAULT 0,
    total_stars INT DEFAULT 0,
    total_merges INT DEFAULT 0,
    current_stage INT DEFAULT 1,
    current_level INT DEFAULT 1,
    levels_completed INT DEFAULT 0,
    best_completion_time INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_played TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- Level progress per player
CREATE TABLE IF NOT EXISTS level_progress (
    id INT AUTO_INCREMENT PRIMARY KEY,
    player_id INT NOT NULL,
    stage_num INT NOT NULL,
    level_num INT NOT NULL,
    completed BOOLEAN DEFAULT FALSE,
    stars INT DEFAULT 0,
    best_score INT DEFAULT 0,
    best_time_seconds INT DEFAULT 0,
    best_moves INT DEFAULT 0,
    attempts INT DEFAULT 0,
    last_played TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE,
    UNIQUE KEY uq_player_level (player_id, stage_num, level_num)
) ENGINE=InnoDB;

-- Saved board state (for continue/resume)
CREATE TABLE IF NOT EXISTS board_state (
    id INT AUTO_INCREMENT PRIMARY KEY,
    player_id INT NOT NULL,
    stage_num INT NOT NULL,
    level_num INT NOT NULL,
    board_json TEXT NOT NULL,
    score INT DEFAULT 0,
    moves INT DEFAULT 0,
    remaining_time INT DEFAULT 0,
    goal_progress_json TEXT,
    combo INT DEFAULT 0,
    saved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE,
    UNIQUE KEY uq_player_board (player_id)
) ENGINE=InnoDB;

-- Global leaderboard
CREATE TABLE IF NOT EXISTS leaderboard (
    id INT AUTO_INCREMENT PRIMARY KEY,
    player_id INT NOT NULL,
    player_name VARCHAR(50) NOT NULL,
    stage_num INT NOT NULL,
    level_num INT NOT NULL,
    completion_time INT NOT NULL,
    score INT NOT NULL,
    moves INT NOT NULL,
    stars INT NOT NULL,
    completed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE,
    INDEX idx_level (stage_num, level_num),
    INDEX idx_completed_at (completed_at)
) ENGINE=InnoDB;

-- Achievements per player
CREATE TABLE IF NOT EXISTS achievements (
    id INT AUTO_INCREMENT PRIMARY KEY,
    player_id INT NOT NULL,
    achievement_key VARCHAR(50) NOT NULL,
    unlocked BOOLEAN DEFAULT FALSE,
    progress INT DEFAULT 0,
    max_progress INT DEFAULT 1,
    unlocked_at TIMESTAMP NULL,
    FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE,
    UNIQUE KEY uq_player_achievement (player_id, achievement_key)
) ENGINE=InnoDB;

-- Settings per player
CREATE TABLE IF NOT EXISTS settings (
    player_id INT PRIMARY KEY,
    music_enabled BOOLEAN DEFAULT TRUE,
    sound_enabled BOOLEAN DEFAULT TRUE,
    animations_enabled BOOLEAN DEFAULT TRUE,
    notifications_enabled BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (player_id) REFERENCES players(id) ON DELETE CASCADE
) ENGINE=InnoDB;
