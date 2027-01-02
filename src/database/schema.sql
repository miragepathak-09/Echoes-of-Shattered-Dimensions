-- Echoes of Shattered Dimensions — MySQL schema
-- Run this script manually, or let DatabaseConfig bootstrap the same structure
-- automatically on first connection. All statements are idempotent.

-- Dedicated database for accounts, progress, leaderboard and settings.
CREATE DATABASE IF NOT EXISTS echoes_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE echoes_db;

-- Registered accounts. Passwords and security answers are stored as salted SHA-256
-- hashes; failed_attempts / locked_until_ms implement the temporary login lockout.
CREATE TABLE IF NOT EXISTS users (
    user_id VARCHAR(64) PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    email VARCHAR(160) NOT NULL DEFAULT '',
    password_hash VARCHAR(128) NOT NULL,
    salt VARCHAR(64) NOT NULL,
    security_question VARCHAR(255) NOT NULL,
    security_answer_hash VARCHAR(128) NOT NULL,
    rank_title VARCHAR(64) NOT NULL DEFAULT 'PENITENT · RANK I',
    created_at VARCHAR(64) NOT NULL,
    failed_attempts INT NOT NULL DEFAULT 0,
    locked_until_ms BIGINT NOT NULL DEFAULT 0
);

-- One row per player: campaign unlocks, best scores/times, character ranks,
-- loadout and lifetime stats. Child of users, cascaded on account deletion.
CREATE TABLE IF NOT EXISTS player_progress (
    user_id VARCHAR(64) PRIMARY KEY,
    unlocked_levels TEXT NOT NULL,
    completed_levels TEXT NOT NULL,
    defeated_bosses TEXT NOT NULL,
    best_scores_json TEXT NOT NULL,
    best_times_json TEXT NOT NULL,
    total_score INT NOT NULL DEFAULT 0,
    essences INT NOT NULL DEFAULT 0,
    xp INT NOT NULL DEFAULT 0,
    warrior_level INT NOT NULL DEFAULT 1,
    skill_points INT NOT NULL DEFAULT 0,
    vitality_rank INT NOT NULL DEFAULT 0,
    might_rank INT NOT NULL DEFAULT 0,
    agility_rank INT NOT NULL DEFAULT 0,
    mastery_rank INT NOT NULL DEFAULT 0,
    achievements_json TEXT NULL,
    loadout_json TEXT NULL,
    deaths INT NOT NULL DEFAULT 0,
    time_played_seconds BIGINT NOT NULL DEFAULT 0,
    last_played_level_id VARCHAR(32) NOT NULL DEFAULT 'LEVEL_1',
    CONSTRAINT fk_progress_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- Completed runs ranked by score (then fastest time). Rows reference the owning user.
CREATE TABLE IF NOT EXISTS leaderboard_entries (
    entry_id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    username VARCHAR(64) NOT NULL,
    level_id VARCHAR(32) NOT NULL,
    level_name VARCHAR(96) NOT NULL,
    score INT NOT NULL,
    completion_time_seconds DOUBLE NOT NULL,
    deaths_in_run INT NOT NULL DEFAULT 0,
    bosses_defeated INT NOT NULL DEFAULT 0,
    recorded_at VARCHAR(64) NOT NULL,
    CONSTRAINT fk_lb_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- Per-user gameplay preferences stored as a single JSON document.
CREATE TABLE IF NOT EXISTS user_settings (
    user_id VARCHAR(64) PRIMARY KEY,
    settings_json TEXT NOT NULL,
    CONSTRAINT fk_settings_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);
