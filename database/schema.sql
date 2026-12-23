CREATE DATABASE spendwise_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE spendwise_db;
CREATE TABLE users (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, full_name VARCHAR(100) NOT NULL,
 email VARCHAR(190) NOT NULL UNIQUE, password_hash VARCHAR(100) NOT NULL, created_at DATETIME(6) NOT NULL
);
CREATE TABLE categories (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, name VARCHAR(60) NOT NULL,
 type VARCHAR(10) NOT NULL CHECK(type IN ('INCOME','EXPENSE')),
 UNIQUE(user_id,type,name), UNIQUE(user_id,id,type), FOREIGN KEY(user_id) REFERENCES users(id)
);
CREATE TABLE transactions (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, category_id BIGINT NOT NULL,
 title VARCHAR(100) NOT NULL, description VARCHAR(500), amount DECIMAL(19,2) NOT NULL CHECK(amount>0),
 type VARCHAR(10) NOT NULL, transaction_date DATE NOT NULL, created_at DATETIME(6) NOT NULL,
 INDEX(user_id,transaction_date), FOREIGN KEY(user_id) REFERENCES users(id),
 FOREIGN KEY(user_id,category_id,type) REFERENCES categories(user_id,id,type)
);
CREATE TABLE budgets (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, category_id BIGINT,
 budget_month INT NOT NULL CHECK(budget_month BETWEEN 1 AND 12), budget_year INT NOT NULL,
 amount DECIMAL(19,2) NOT NULL CHECK(amount>0), created_at DATETIME(6) NOT NULL,
 scope_id BIGINT GENERATED ALWAYS AS (COALESCE(category_id,0)) STORED,
 UNIQUE(user_id,budget_year,budget_month,scope_id),
 FOREIGN KEY(user_id) REFERENCES users(id), FOREIGN KEY(user_id,category_id) REFERENCES categories(user_id,id)
);
