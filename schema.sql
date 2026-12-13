-- Run this once in MySQL: mysql -u root -p < schema.sql
CREATE DATABASE IF NOT EXISTS hotel_db;
USE hotel_db;

CREATE TABLE IF NOT EXISTS rooms (
    room_id         INT AUTO_INCREMENT PRIMARY KEY,
    room_number     VARCHAR(10)  NOT NULL UNIQUE,
    room_type       VARCHAR(20)  NOT NULL,          -- SINGLE, DOUBLE, DELUXE, SUITE
    price_per_night DECIMAL(10,2) NOT NULL CHECK (price_per_night > 0)
);

CREATE TABLE IF NOT EXISTS customers (
    customer_id INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    phone       VARCHAR(15)  NOT NULL UNIQUE,
    email       VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS bookings (
    booking_id   INT AUTO_INCREMENT PRIMARY KEY,
    customer_id  INT NOT NULL,
    room_id      INT NOT NULL,
    check_in     DATE NOT NULL,
    check_out    DATE NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    status       VARCHAR(15) NOT NULL DEFAULT 'CONFIRMED',  -- CONFIRMED, CANCELLED, COMPLETED
    FOREIGN KEY (customer_id) REFERENCES customers(customer_id),
    FOREIGN KEY (room_id)     REFERENCES rooms(room_id),
    CHECK (check_out > check_in)
);

-- Sample data
INSERT IGNORE INTO rooms (room_number, room_type, price_per_night) VALUES
 ('101','SINGLE',1200.00), ('102','SINGLE',1200.00),
 ('201','DOUBLE',2000.00), ('202','DOUBLE',2000.00),
 ('301','DELUXE',3500.00), ('401','SUITE',6000.00);
