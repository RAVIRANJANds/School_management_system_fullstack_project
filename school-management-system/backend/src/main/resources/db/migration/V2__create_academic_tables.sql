-- =====================================================================
-- V2: Academic structure - classes, subjects, teachers, sections, students
-- =====================================================================

CREATE TABLE school_classes (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    name           VARCHAR(50)   NOT NULL,          -- e.g. "Grade 5"
    grade_level    INT           NOT NULL,          -- e.g. 5 (used for sorting)
    academic_year  VARCHAR(9)    NOT NULL,          -- e.g. "2026-2027"
    description    VARCHAR(255),
    created_at     DATETIME(6)   NOT NULL,
    updated_at     DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_school_classes_name_year UNIQUE (name, academic_year)
) ENGINE = InnoDB;

CREATE TABLE subjects (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    code         VARCHAR(20)   NOT NULL,            -- e.g. "MATH5"
    name         VARCHAR(100)  NOT NULL,
    description  VARCHAR(255),
    created_at   DATETIME(6)   NOT NULL,
    updated_at   DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_subjects_code UNIQUE (code)
) ENGINE = InnoDB;

-- Many-to-Many: which subjects are taught in which class
CREATE TABLE class_subjects (
    class_id    BIGINT NOT NULL,
    subject_id  BIGINT NOT NULL,
    PRIMARY KEY (class_id, subject_id),
    CONSTRAINT fk_class_subjects_class FOREIGN KEY (class_id) REFERENCES school_classes (id) ON DELETE CASCADE,
    CONSTRAINT fk_class_subjects_subject FOREIGN KEY (subject_id) REFERENCES subjects (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE teachers (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    user_id         BIGINT,                          -- optional login account (One-to-One)
    employee_code   VARCHAR(30)   NOT NULL,
    first_name      VARCHAR(50)   NOT NULL,
    last_name       VARCHAR(50)   NOT NULL,
    email           VARCHAR(100)  NOT NULL,
    phone           VARCHAR(20),
    gender          VARCHAR(10),
    qualification   VARCHAR(100),
    specialization  VARCHAR(100),
    joining_date    DATE,
    status          VARCHAR(20)   NOT NULL,
    created_at      DATETIME(6)   NOT NULL,
    updated_at      DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_teachers_employee_code UNIQUE (employee_code),
    CONSTRAINT uk_teachers_email UNIQUE (email),
    CONSTRAINT uk_teachers_user UNIQUE (user_id),
    CONSTRAINT fk_teachers_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_teachers_name (last_name, first_name)
) ENGINE = InnoDB;

CREATE TABLE sections (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    class_id          BIGINT       NOT NULL,
    name              VARCHAR(10)  NOT NULL,         -- e.g. "A"
    capacity          INT          NOT NULL,
    room_number       VARCHAR(20),
    class_teacher_id  BIGINT,
    created_at        DATETIME(6)  NOT NULL,
    updated_at        DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_sections_class_name UNIQUE (class_id, name),
    CONSTRAINT fk_sections_class FOREIGN KEY (class_id) REFERENCES school_classes (id),
    CONSTRAINT fk_sections_class_teacher FOREIGN KEY (class_teacher_id) REFERENCES teachers (id) ON DELETE SET NULL
) ENGINE = InnoDB;

CREATE TABLE students (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    user_id           BIGINT,                         -- optional login account (One-to-One)
    admission_number  VARCHAR(30)   NOT NULL,
    roll_number       INT           NOT NULL,
    first_name        VARCHAR(50)   NOT NULL,
    last_name         VARCHAR(50)   NOT NULL,
    date_of_birth     DATE          NOT NULL,
    gender            VARCHAR(10)   NOT NULL,
    email             VARCHAR(100),
    phone             VARCHAR(20),
    address           VARCHAR(255),
    guardian_name     VARCHAR(100)  NOT NULL,
    guardian_phone    VARCHAR(20)   NOT NULL,
    admission_date    DATE          NOT NULL,
    section_id        BIGINT        NOT NULL,
    status            VARCHAR(20)   NOT NULL,
    created_at        DATETIME(6)   NOT NULL,
    updated_at        DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_students_admission_number UNIQUE (admission_number),
    CONSTRAINT uk_students_email UNIQUE (email),
    CONSTRAINT uk_students_user UNIQUE (user_id),
    CONSTRAINT uk_students_section_roll UNIQUE (section_id, roll_number),
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_students_section FOREIGN KEY (section_id) REFERENCES sections (id),
    INDEX idx_students_name (last_name, first_name),
    INDEX idx_students_first_name (first_name),
    INDEX idx_students_status (status)
) ENGINE = InnoDB;

-- "Teacher X teaches Subject Y to Section Z" - a 3-way relationship needs its own table
CREATE TABLE teaching_assignments (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    teacher_id  BIGINT       NOT NULL,
    section_id  BIGINT       NOT NULL,
    subject_id  BIGINT       NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_teaching_assignments_section_subject UNIQUE (section_id, subject_id),
    CONSTRAINT fk_teaching_assignments_teacher FOREIGN KEY (teacher_id) REFERENCES teachers (id),
    CONSTRAINT fk_teaching_assignments_section FOREIGN KEY (section_id) REFERENCES sections (id) ON DELETE CASCADE,
    CONSTRAINT fk_teaching_assignments_subject FOREIGN KEY (subject_id) REFERENCES subjects (id),
    INDEX idx_teaching_assignments_teacher (teacher_id)
) ENGINE = InnoDB;

CREATE TABLE timetable_slots (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    assignment_id  BIGINT       NOT NULL,
    day_of_week    VARCHAR(10)  NOT NULL,             -- MONDAY ... SUNDAY
    start_time     TIME         NOT NULL,
    end_time       TIME         NOT NULL,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_timetable_slots_assignment_day_start UNIQUE (assignment_id, day_of_week, start_time),
    CONSTRAINT fk_timetable_slots_assignment FOREIGN KEY (assignment_id) REFERENCES teaching_assignments (id) ON DELETE CASCADE
) ENGINE = InnoDB;
