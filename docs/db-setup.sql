-- BriefReady MySQL Setup Script
-- Run as a privileged MySQL administrator (e.g., mysql -u root -p < docs/db-setup.sql)

CREATE DATABASE IF NOT EXISTS briefready_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'briefready_app'@'localhost'
  IDENTIFIED BY 'CHANGE_ME_STRONG_PASSWORD';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP
  ON briefready_db.*
  TO 'briefready_app'@'localhost';

FLUSH PRIVILEGES;
