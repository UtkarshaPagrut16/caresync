-- Deletes ALL CareSync data so the demo seed runs again on the next backend start
-- (only when SEED_DEMO_DATA=true). Use on your own laptop only.
DROP DATABASE IF EXISTS caresync_db;
CREATE DATABASE caresync_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
