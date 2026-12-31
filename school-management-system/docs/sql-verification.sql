-- =====================================================================
-- SQL queries to VERIFY what the application did.
-- Run them in MySQL Workbench / DBeaver / the mysql CLI against school_db.
-- =====================================================================

-- 1) Did Flyway run every migration?
SELECT version, description, success, installed_on FROM flyway_schema_history ORDER BY installed_rank;

-- 2) Users and their roles (passwords are BCrypt hashes, never plain text)
SELECT u.id, u.username, u.enabled, GROUP_CONCAT(r.name) AS roles, LEFT(u.password_hash, 7) AS hash_prefix
FROM users u JOIN user_roles ur ON ur.user_id = u.id JOIN roles r ON r.id = ur.role_id
GROUP BY u.id;

-- 3) Refresh tokens: only SHA-256 hashes are stored; rotated ones are revoked
SELECT user_id, LEFT(token_hash, 12) AS hash, expires_at, revoked, created_at
FROM refresh_tokens ORDER BY created_at DESC LIMIT 10;

-- 4) Students with their class/section
SELECT s.admission_number, s.roll_number, CONCAT(s.first_name, ' ', s.last_name) AS name,
       c.name AS class_name, sec.name AS section, s.status
FROM students s JOIN sections sec ON sec.id = s.section_id JOIN school_classes c ON c.id = sec.class_id
ORDER BY c.grade_level, sec.name, s.roll_number;

-- 5) Section occupancy vs capacity
SELECT c.name, sec.name AS section, sec.capacity,
       SUM(s.status = 'ACTIVE') AS active_students
FROM sections sec JOIN school_classes c ON c.id = sec.class_id
LEFT JOIN students s ON s.section_id = sec.id
GROUP BY sec.id;

-- 6) Library: available copies must equal total minus active issues
SELECT b.title, b.total_copies, b.available_copies,
       (SELECT COUNT(*) FROM book_issues i WHERE i.book_id = b.id AND i.status = 'ISSUED') AS active_issues,
       b.total_copies - b.available_copies AS should_equal_active_issues,
       b.version AS optimistic_lock_version
FROM books b;

-- 7) Overdue books and the fine they will get (5.00 per day by default)
SELECT i.id, b.title, CONCAT(s.first_name, ' ', s.last_name) AS student, i.due_date,
       DATEDIFF(CURDATE(), i.due_date) AS days_late, DATEDIFF(CURDATE(), i.due_date) * 5.00 AS fine_if_returned_today
FROM book_issues i JOIN books b ON b.id = i.book_id JOIN students s ON s.id = i.student_id
WHERE i.status = 'ISSUED' AND i.due_date < CURDATE();

-- 8) Bus occupancy
SELECT bu.registration_number, bu.capacity, COUNT(a.id) AS allocated, bu.capacity - COUNT(a.id) AS free_seats
FROM buses bu LEFT JOIN student_bus_allocations a ON a.bus_id = bu.id AND a.active = TRUE
GROUP BY bu.id;

-- 9) Fees: amount_paid must equal the sum of payments
SELECT f.id, f.description, f.amount_due, f.amount_paid, f.status,
       COALESCE((SELECT SUM(p.amount) FROM fee_payments p WHERE p.fee_id = f.id), 0) AS sum_of_payments
FROM fees f;

-- 10) Payments with receipt numbers
SELECT p.receipt_number, p.amount, p.method, p.transaction_ref, p.payment_date, p.recorded_by
FROM fee_payments p ORDER BY p.payment_date DESC;

-- 11) Transactional OUTBOX: rows should move PENDING -> PUBLISHED within seconds
SELECT id, event_type, aggregate_id, topic, status, attempts, last_error, created_at, published_at
FROM outbox_events ORDER BY id DESC LIMIT 20;

-- 12) Kafka consumers' output: audit log + notifications (one row per event, never duplicated)
SELECT event_type, COUNT(*) FROM audit_logs GROUP BY event_type;
SELECT recipient_type, title, message, created_at FROM notifications ORDER BY id DESC LIMIT 10;

-- 13) Attendance for a day (the unique key prevents double marking)
SELECT a.attendance_date, CONCAT(s.first_name, ' ', s.last_name) AS student, a.status, a.marked_by
FROM student_attendance a JOIN students s ON s.id = a.student_id
WHERE a.attendance_date = CURDATE();

-- 14) Monthly attendance % per student (LATE counts as attended)
SELECT CONCAT(s.first_name, ' ', s.last_name) AS student,
       ROUND(100 * SUM(a.status IN ('PRESENT', 'LATE')) / COUNT(*), 1) AS attendance_pct
FROM student_attendance a JOIN students s ON s.id = a.student_id
WHERE a.attendance_date BETWEEN '2026-12-01' AND '2026-12-31'
GROUP BY s.id;
