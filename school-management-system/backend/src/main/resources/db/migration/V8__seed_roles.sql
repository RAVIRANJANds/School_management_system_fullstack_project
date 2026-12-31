-- =====================================================================
-- V8: Seed the five application roles.
-- The first ADMIN user is created at startup by DataInitializer using
-- credentials YOU provide via configuration (never hard-coded here).
-- =====================================================================
INSERT INTO roles (name, created_at, updated_at) VALUES
    ('ADMIN',             NOW(6), NOW(6)),
    ('TEACHER',           NOW(6), NOW(6)),
    ('STUDENT',           NOW(6), NOW(6)),
    ('LIBRARIAN',         NOW(6), NOW(6)),
    ('TRANSPORT_MANAGER', NOW(6), NOW(6));
