-- =====================================================================
-- V3: Attendance - separate tables for students and teachers
-- =====================================================================

CREATE TABLE student_attendance (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    student_id       BIGINT        NOT NULL,
    section_id       BIGINT        NOT NULL,
    attendance_date  DATE          NOT NULL,
    status           VARCHAR(10)   NOT NULL,          -- PRESENT / ABSENT / LATE / LEAVE
    remarks          VARCHAR(255),
    marked_by        VARCHAR(50)   NOT NULL,
    created_at       DATETIME(6)   NOT NULL,
    updated_at       DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_student_attendance_student_date UNIQUE (student_id, attendance_date),
    CONSTRAINT fk_student_attendance_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE,
    CONSTRAINT fk_student_attendance_section FOREIGN KEY (section_id) REFERENCES sections (id),
    INDEX idx_student_attendance_section_date (section_id, attendance_date)
) ENGINE = InnoDB;

CREATE TABLE teacher_attendance (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    teacher_id       BIGINT        NOT NULL,
    attendance_date  DATE          NOT NULL,
    status           VARCHAR(10)   NOT NULL,
    remarks          VARCHAR(255),
    marked_by        VARCHAR(50)   NOT NULL,
    created_at       DATETIME(6)   NOT NULL,
    updated_at       DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_teacher_attendance_teacher_date UNIQUE (teacher_id, attendance_date),
    CONSTRAINT fk_teacher_attendance_teacher FOREIGN KEY (teacher_id) REFERENCES teachers (id) ON DELETE CASCADE,
    INDEX idx_teacher_attendance_date (attendance_date)
) ENGINE = InnoDB;
