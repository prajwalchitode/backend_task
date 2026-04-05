
CREATE DATABASE IF NOT EXISTS auth_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE auth_db;

CREATE TABLE IF NOT EXISTS users (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    username             VARCHAR(50)  NOT NULL,
    email                VARCHAR(100) NOT NULL,
    password             VARCHAR(255) NOT NULL,
    role                 ENUM('USER','ADMIN') NOT NULL DEFAULT 'USER',
    refresh_token        TEXT,
    refresh_token_expiry DATETIME,
    enabled              TINYINT(1)   NOT NULL DEFAULT 1,
    created_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_email    (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


INSERT IGNORE INTO users (username, email, password, role, enabled)
VALUES (
    'admin',
    'admin@taskapp.com',
    '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',
    'ADMIN',
    1
);


CREATE DATABASE IF NOT EXISTS task_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE task_db;

CREATE TABLE IF NOT EXISTS tasks (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(200)                          NOT NULL,
    description TEXT,
    status      ENUM('PENDING','IN_PROGRESS','COMPLETED') NOT NULL DEFAULT 'PENDING',
    created_by  VARCHAR(100)                          NOT NULL,
    created_at  DATETIME                              NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME                              NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version     BIGINT                                NOT NULL DEFAULT 0,
    INDEX idx_task_created_by (created_by),
    INDEX idx_task_status     (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
