-- ============================================================
--  Task Manager DB Setup Script
--  Run this once in MySQL Workbench or terminal:
--  mysql -u root -p < setup.sql
-- ============================================================

-- Create database
CREATE DATABASE IF NOT EXISTS task_manager_db;
USE task_manager_db;

-- Create tasks table
CREATE TABLE IF NOT EXISTS tasks (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(255)  NOT NULL,
    priority    VARCHAR(20)   NOT NULL,
    status      VARCHAR(20)   NOT NULL DEFAULT 'Pending',
    due_date    DATETIME      NOT NULL,
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Optional: insert some sample data to test
INSERT INTO tasks (title, priority, status, due_date) VALUES
('Fix login bug',        'High',   'Pending',   DATE_ADD(NOW(), INTERVAL 1 DAY)),
('Write unit tests',     'Medium', 'Pending',   DATE_ADD(NOW(), INTERVAL 3 DAY)),
('Update documentation', 'Low',    'Pending',   DATE_ADD(NOW(), INTERVAL 7 DAY)),
('Deploy to production', 'High',   'Completed', DATE_ADD(NOW(), INTERVAL 2 DAY));

SELECT * FROM tasks;
