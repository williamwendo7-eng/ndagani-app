-- =====================================================================
-- schema.sql : Ndagani Agrovet POS  (CAT 1, ACSC 332)
-- Run with:  mysql -u root -p < schema.sql
-- WARNING: this script DROPS and recreates the four tables, so every run
--          resets the data to the sample data below.
-- Sample logins:  admin/admin123   supervisor/super123   cashier/cash123
-- Passwords are stored as PBKDF2WithHmacSHA256 salted hashes
-- (format  iterations:saltBase64:hashBase64), never in plain text.
-- =====================================================================
CREATE DATABASE IF NOT EXISTS ndagani_pos
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ndagani_pos;

DROP TABLE IF EXISTS sale_items;
DROP TABLE IF EXISTS sales;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
  user_id       INT AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(30)  NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role          ENUM('CASHIER','SUPERVISOR','ADMIN') NOT NULL
);

CREATE TABLE products (
  product_id    INT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(80)   NOT NULL,
  category      VARCHAR(40)   NOT NULL,
  unit_price    DECIMAL(10,2) NOT NULL,
  stock         INT           NOT NULL,
  reorder_level INT           NOT NULL
);

CREATE TABLE sales (
  sale_id        INT AUTO_INCREMENT PRIMARY KEY,
  user_id        INT           NOT NULL,
  sale_time      DATETIME      NOT NULL,
  payment_method ENUM('CASH','MPESA') NOT NULL,
  mpesa_code     VARCHAR(10),
  total          DECIMAL(10,2) NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE sale_items (
  sale_id    INT           NOT NULL,
  product_id INT           NOT NULL,
  quantity   INT           NOT NULL,
  line_total DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (sale_id, product_id),
  FOREIGN KEY (sale_id)    REFERENCES sales(sale_id),
  FOREIGN KEY (product_id) REFERENCES products(product_id)
);

-- One user for each role --------------------------------------------------
INSERT INTO users (username, password_hash, role) VALUES
  ('admin', '65536:LbnUq7G852UxooLTDE93mg==:m8S5i31N8Xq9AmNh2iHtW9oGGLylpQRtPZ26nR0TEsM=', 'ADMIN'),
  ('supervisor', '65536:KvTAulcLke0JY+uH/sHO2g==:5lS/qi9CDFdip418I6qxSXCdV/GnOA3bk0tjoWqup4E=', 'SUPERVISOR'),
  ('cashier', '65536:PZTDxa0XzEz8ct3wOMlIzA==:gV0n+B8oVyplKb4FoYl5gQlBvGOc4HKpZOvl+p+xz/Q=', 'CASHIER');

-- 16 products in 4 categories -------------------------------------------------
-- (name, category, unit_price, stock, reorder_level)
-- DAP has only 4 in stock, like the case study: ideal for the rollback demo.
-- DAP (4<=10), Urea (6<=10) and Albendazole (8<=8) are at or below reorder level.
INSERT INTO products (name, category, unit_price, stock, reorder_level) VALUES
  ('Maize Seed H614 2kg',          'Seeds',            450.00, 120, 20),
  ('Kale (Sukuma Wiki) Seed 100g', 'Seeds',            180.00,  80, 15),
  ('Tomato Seed Moneymaker 50g',   'Seeds',            350.00,  60, 10),
  ('Bean Seed Rose Coco 1kg',      'Seeds',            220.00,  90, 20),
  ('DAP Fertiliser 50kg',          'Fertiliser',      6200.00,   4, 10),
  ('CAN Fertiliser 50kg',          'Fertiliser',      4800.00,  35, 10),
  ('NPK 17:17:17 Fertiliser 50kg', 'Fertiliser',      5600.00,  25, 10),
  ('Urea Fertiliser 50kg',         'Fertiliser',      5200.00,   6, 10),
  ('Dairy Meal 70kg',              'Animal Feeds',    3200.00,  40, 10),
  ('Layers Mash 70kg',             'Animal Feeds',    3400.00,  30, 10),
  ('Chick Mash 20kg',              'Animal Feeds',    1650.00,  45, 12),
  ('Pig Finisher Meal 70kg',       'Animal Feeds',    3100.00,  18,  8),
  ('Oxytetracycline 20% 100ml',    'Veterinary Drugs', 650.00,  50, 10),
  ('Albendazole Dewormer 1L',      'Veterinary Drugs',1200.00,   8,  8),
  ('Acaricide Tick Spray 1L',      'Veterinary Drugs', 950.00,  22, 10),
  ('Multivitamin Injection 100ml', 'Veterinary Drugs', 780.00,  28, 10);
