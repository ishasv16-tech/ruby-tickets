-- Concert tickets (Jennie, BTS, BLACKPINK): schema, trigger, view and demo data (MySQL 8)
CREATE DATABASE IF NOT EXISTS ruby_tickets;
USE ruby_tickets;

-- 3NF: concerts, seats and bookings each describe one thing; seats point at both.
CREATE TABLE concerts (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  artist          VARCHAR(40)  NOT NULL,
  title           VARCHAR(120) NOT NULL,
  city            VARCHAR(80)  NOT NULL,
  venue           VARCHAR(120) NOT NULL,
  show_date       DATETIME     NOT NULL,
  total_seats     INT NOT NULL DEFAULT 0,
  available_seats INT NOT NULL DEFAULT 0,
  CONSTRAINT chk_available CHECK (available_seats >= 0)
);

CREATE TABLE bookings (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  reference     VARCHAR(12)  NOT NULL UNIQUE,
  concert_id    BIGINT       NOT NULL,
  customer_name VARCHAR(80)  NOT NULL,
  email         VARCHAR(120) NOT NULL,
  total_amount  DECIMAL(10,2) NOT NULL,
  status        ENUM('CONFIRMED','CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_booking_concert FOREIGN KEY (concert_id) REFERENCES concerts(id),
  INDEX idx_booking_email (email)
);

-- A seat lives in a block (stadiums have many blocks, small halls use the single block MAIN).
-- The unique key starts with (concert_id, block_name), so "all seats of one block" is an index lookup.
CREATE TABLE seats (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  concert_id  BIGINT        NOT NULL,
  section     VARCHAR(10)   NOT NULL,
  block_name  VARCHAR(8)    NOT NULL,
  row_label   CHAR(1)       NOT NULL,
  seat_number INT           NOT NULL,
  price       DECIMAL(10,2) NOT NULL,
  status      ENUM('AVAILABLE','BOOKED') NOT NULL DEFAULT 'AVAILABLE',
  booking_id  BIGINT NULL,
  CONSTRAINT uq_seat UNIQUE (concert_id, block_name, row_label, seat_number),
  CONSTRAINT fk_seat_concert FOREIGN KEY (concert_id) REFERENCES concerts(id) ON DELETE CASCADE,
  CONSTRAINT fk_seat_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE SET NULL
);

-- Trigger: keep concerts.available_seats in sync whenever a seat is booked or released.
DELIMITER //
CREATE TRIGGER trg_seat_availability
AFTER UPDATE ON seats
FOR EACH ROW
BEGIN
  IF OLD.status = 'AVAILABLE' AND NEW.status = 'BOOKED' THEN
    UPDATE concerts SET available_seats = available_seats - 1 WHERE id = NEW.concert_id;
  ELSEIF OLD.status = 'BOOKED' AND NEW.status = 'AVAILABLE' THEN
    UPDATE concerts SET available_seats = available_seats + 1 WHERE id = NEW.concert_id;
  END IF;
END//
DELIMITER ;

-- View: sales summary per show (used by GET /api/stats).
CREATE VIEW v_concert_sales AS
SELECT c.id AS concert_id,
       c.artist,
       c.city,
       c.show_date,
       c.total_seats,
       c.available_seats,
       c.total_seats - c.available_seats AS sold_seats,
       COALESCE(SUM(CASE WHEN b.status = 'CONFIRMED' THEN b.total_amount END), 0) AS revenue
FROM concerts c
LEFT JOIN bookings b ON b.concert_id = c.id
GROUP BY c.id, c.artist, c.city, c.show_date, c.total_seats, c.available_seats;

-- ---------- Demo shows (sample data, not real tour dates) ----------
INSERT INTO concerts (artist, title, city, venue, show_date) VALUES
  ('Jennie',    'Jennie - Ruby Live',        'Seoul',     'Seoul Dome Arena',     '2027-03-14 19:00:00'),
  ('Jennie',    'Jennie - Ruby Live',        'Bangkok',   'Bangkok Royal Hall',   '2027-03-28 19:30:00'),
  ('Jennie',    'Jennie - Ruby Live',        'Singapore', 'Singapore Bay Arena',  '2027-04-10 20:00:00'),
  ('Jennie',    'Jennie - Ruby Live',        'Mumbai',    'Mumbai Grand Arena',   '2027-04-24 19:00:00'),
  ('BLACKPINK', 'BLACKPINK - Pink Room',     'Seoul',     'Hongdae Live Room',    '2027-05-08 20:00:00'),
  ('BTS',       'BTS - Stadium Live',        'Seoul',     'Seoul Grand Stadium',  '2027-06-12 18:00:00'),
  ('BTS',       'BTS - Stadium Live',        'Mumbai',    'Mumbai Mega Stadium',  '2027-06-26 18:30:00');

-- Jennie: 20,000 seats per show (20 blocks x 20 rows x 50 seats)
INSERT INTO seats (concert_id, section, block_name, row_label, seat_number, price)
WITH RECURSIVE nums AS (
  SELECT 1 AS n UNION ALL SELECT n + 1 FROM nums WHERE n < 50
)
SELECT c.id,
       CASE WHEN b.n <= 4 THEN 'VIP'
            WHEN b.n <= 12 THEN 'R'
            ELSE 'S' END,
       CONCAT('J', b.n),
       CHAR(64 + r.n),
       st.n,
       CASE WHEN b.n <= 4 THEN 12000.00
            WHEN b.n <= 12 THEN 7500.00
            ELSE 4500.00 END
FROM concerts c
CROSS JOIN nums b
JOIN nums r ON r.n <= 20
JOIN nums st ON st.n <= 50
WHERE c.artist = 'Jennie'
  AND b.n <= 20
ORDER BY c.id, b.n, r.n, st.n;

-- BLACKPINK: 25,000 seats (25 blocks x 25 rows x 40 seats)
INSERT INTO seats (concert_id, section, block_name, row_label, seat_number, price)
WITH RECURSIVE nums AS (
  SELECT 1 AS n UNION ALL SELECT n + 1 FROM nums WHERE n < 40
)
SELECT c.id,
       CASE WHEN b.n <= 5 THEN 'VIP'
            WHEN b.n <= 15 THEN 'R'
            ELSE 'S' END,
       CONCAT('P', b.n),
       CHAR(64 + r.n),
       st.n,
       CASE WHEN b.n <= 5 THEN 25000.00
            WHEN b.n <= 15 THEN 18000.00
            ELSE 12000.00 END
FROM concerts c
CROSS JOIN nums b
JOIN nums r ON r.n <= 25
JOIN nums st ON st.n <= 40
WHERE c.artist = 'BLACKPINK'
  AND b.n <= 25
ORDER BY c.id, b.n, r.n, st.n;

-- BTS: 50,000 seats per stadium = 100 blocks x 20 rows x 25 seats
--   F1-F10 floor (VIP) 5,000 | L1-L30 lower bowl (R) 15,000 | U1-U60 upper bowl (S) 30,000
INSERT INTO seats (concert_id, section, block_name, row_label, seat_number, price)
WITH RECURSIVE nums AS (
  SELECT 1 AS n UNION ALL SELECT n + 1 FROM nums WHERE n < 60
),
block_defs AS (
  SELECT 1 AS ord, n AS i, CONCAT('F', n) AS b, 'VIP' AS s, 15000.00 AS p FROM nums WHERE n <= 10
  UNION ALL
  SELECT 2, n, CONCAT('L', n), 'R', 8000.00 FROM nums WHERE n <= 30
  UNION ALL
  SELECT 3, n, CONCAT('U', n), 'S', 3500.00 FROM nums WHERE n <= 60
)
SELECT c.id, bd.s, bd.b, CHAR(64 + r.n), st.n, bd.p
FROM concerts c
CROSS JOIN block_defs bd
JOIN nums r  ON r.n  <= 20
JOIN nums st ON st.n <= 25
WHERE c.artist = 'BTS'
ORDER BY c.id, bd.ord, bd.i, r.n, st.n;

UPDATE concerts c
SET total_seats     = (SELECT COUNT(*) FROM seats s WHERE s.concert_id = c.id),
    available_seats = total_seats;
