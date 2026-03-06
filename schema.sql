-- ============================================================
-- TaskFlow Database Schema
-- Run this script once before starting the application
-- ============================================================

CREATE DATABASE IF NOT EXISTS taskflow_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE taskflow_db;

-- ── categories ──────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS categories (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL UNIQUE,
    color_code VARCHAR(7)   NOT NULL DEFAULT '#0078D4'
);

-- ── tasks ────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tasks (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(500)  NOT NULL,
    description TEXT,
    notes       TEXT,
    priority    ENUM('LOW','MEDIUM','HIGH') NOT NULL DEFAULT 'MEDIUM',
    status      ENUM('PENDING','COMPLETED') NOT NULL DEFAULT 'PENDING',
    due_date    DATETIME,
    category_id INT,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_task_category FOREIGN KEY (category_id)
        REFERENCES categories(id) ON DELETE SET NULL
);

-- ── subtasks ─────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS subtasks (
    id      INT AUTO_INCREMENT PRIMARY KEY,
    task_id INT NOT NULL,
    title   VARCHAR(500) NOT NULL,
    status  ENUM('PENDING','COMPLETED') NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_subtask_task FOREIGN KEY (task_id)
        REFERENCES tasks(id) ON DELETE CASCADE
);

-- ── Default categories ────────────────────────────────────────
INSERT IGNORE INTO categories (name, color_code) VALUES
    ('Professional', '#0078D4'),
    ('Health',       '#107C10'),
    ('Daily',        '#CA5010'),
    ('Personal',     '#8764B8');

-- ── attachments ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS attachments (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    task_id     INT NOT NULL,
    file_name   VARCHAR(500)  NOT NULL,
    file_path   VARCHAR(1000) NOT NULL,
    file_size   BIGINT NOT NULL DEFAULT 0,
    uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_attachment_task FOREIGN KEY (task_id)
        REFERENCES tasks(id) ON DELETE CASCADE
);

-- ── users (for login) ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(64)  NOT NULL,
    email         VARCHAR(200),
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);