-- =====================================================================
-- V4: Library - categories, books, issues
-- =====================================================================

CREATE TABLE book_categories (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    name         VARCHAR(100)  NOT NULL,
    description  VARCHAR(255),
    created_at   DATETIME(6)   NOT NULL,
    updated_at   DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_book_categories_name UNIQUE (name)
) ENGINE = InnoDB;

CREATE TABLE books (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    isbn              VARCHAR(20)   NOT NULL,
    title             VARCHAR(255)  NOT NULL,
    author            VARCHAR(150)  NOT NULL,
    publisher         VARCHAR(150),
    published_year    INT,
    category_id       BIGINT,
    total_copies      INT           NOT NULL,
    available_copies  INT           NOT NULL,
    shelf_location    VARCHAR(50),
    version           BIGINT        NOT NULL DEFAULT 0,   -- optimistic locking (@Version)
    created_at        DATETIME(6)   NOT NULL,
    updated_at        DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_books_isbn UNIQUE (isbn),
    CONSTRAINT fk_books_category FOREIGN KEY (category_id) REFERENCES book_categories (id) ON DELETE SET NULL,
    CONSTRAINT chk_books_copies CHECK (available_copies >= 0 AND available_copies <= total_copies),
    INDEX idx_books_title (title),
    INDEX idx_books_author (author)
) ENGINE = InnoDB;

CREATE TABLE book_issues (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    book_id           BIGINT         NOT NULL,
    student_id        BIGINT         NOT NULL,
    issue_date        DATE           NOT NULL,
    due_date          DATE           NOT NULL,
    return_date       DATE,
    fine_amount       DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status            VARCHAR(10)    NOT NULL,           -- ISSUED / RETURNED
    issued_by         VARCHAR(50)    NOT NULL,
    returned_to       VARCHAR(50),
    -- MySQL has no "partial unique index". This generated column is only
    -- filled while the issue is active, and NULLs never clash in a UNIQUE
    -- index, so the database itself blocks a second active issue of the
    -- same book to the same student.
    active_issue_key  VARCHAR(50) GENERATED ALWAYS AS
                      (IF(status = 'ISSUED', CONCAT(student_id, '-', book_id), NULL)) STORED,
    created_at        DATETIME(6)    NOT NULL,
    updated_at        DATETIME(6)    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_book_issues_active UNIQUE (active_issue_key),
    CONSTRAINT fk_book_issues_book FOREIGN KEY (book_id) REFERENCES books (id),
    CONSTRAINT fk_book_issues_student FOREIGN KEY (student_id) REFERENCES students (id),
    INDEX idx_book_issues_student_status (student_id, status),
    INDEX idx_book_issues_book_status (book_id, status),
    INDEX idx_book_issues_status_due (status, due_date)
) ENGINE = InnoDB;
