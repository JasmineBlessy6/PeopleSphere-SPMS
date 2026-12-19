-- PeopleSphere SPMS - MySQL 8 setup. Run once as the MySQL root user.
-- Tables are created automatically by Hibernate (spring.jpa.hibernate.ddl-auto=update) on first start.
CREATE DATABASE IF NOT EXISTS spms_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- OPTIONAL: dedicated application user (replace the password with your own strong password).
-- CREATE USER IF NOT EXISTS 'spms_user'@'localhost' IDENTIFIED BY 'REPLACE_WITH_STRONG_PASSWORD';
-- GRANT ALL PRIVILEGES ON spms_db.* TO 'spms_user'@'localhost';
-- FLUSH PRIVILEGES;
