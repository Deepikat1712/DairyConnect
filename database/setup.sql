-- Optional: run once in MySQL. The application also creates the database automatically
-- (createDatabaseIfNotExist=true) and creates all tables itself (spring.jpa.hibernate.ddl-auto=update).
CREATE DATABASE IF NOT EXISTS dairyconnect CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Recommended: a dedicated user instead of root
CREATE USER IF NOT EXISTS 'dairy'@'localhost' IDENTIFIED BY 'ChangeThisPassword';
GRANT ALL PRIVILEGES ON dairyconnect.* TO 'dairy'@'localhost';
FLUSH PRIVILEGES;
