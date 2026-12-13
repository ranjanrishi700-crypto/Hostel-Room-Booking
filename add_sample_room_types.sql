USE hotel_db;

-- Add example rooms of every category. Existing room numbers are left unchanged.
INSERT IGNORE INTO rooms (room_number, room_type, price_per_night) VALUES
('101', 'SINGLE', 1200.00),
('102', 'SINGLE', 1200.00),
('201', 'DOUBLE', 2000.00),
('202', 'DOUBLE', 2000.00),
('301', 'DELUXE', 3500.00),
('401', 'SUITE', 6000.00);

-- Check which room types and rooms are now stored.
SELECT room_id, room_number, room_type, price_per_night
FROM rooms
ORDER BY room_type, room_number;
