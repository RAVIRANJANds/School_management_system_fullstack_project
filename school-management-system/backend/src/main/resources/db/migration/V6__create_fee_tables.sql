-- =====================================================================
-- V6: Fees - structures (templates), student fees (bills), payments
-- Money is always DECIMAL, never FLOAT/DOUBLE (which cause rounding errors)
-- =====================================================================

CREATE TABLE fee_structures (
    id             BIGINT          NOT NULL AUTO_INCREMENT,
    class_id       BIGINT          NOT NULL,
    fee_type       VARCHAR(20)     NOT NULL,          -- TUITION, EXAM, ...
    amount         DECIMAL(10, 2)  NOT NULL,
    academic_year  VARCHAR(9)      NOT NULL,
    description    VARCHAR(255),
    created_at     DATETIME(6)     NOT NULL,
    updated_at     DATETIME(6)     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_fee_structures_class_type_year UNIQUE (class_id, fee_type, academic_year),
    CONSTRAINT fk_fee_structures_class FOREIGN KEY (class_id) REFERENCES school_classes (id),
    CONSTRAINT chk_fee_structures_amount CHECK (amount > 0)
) ENGINE = InnoDB;

CREATE TABLE fees (
    id                BIGINT          NOT NULL AUTO_INCREMENT,
    student_id        BIGINT          NOT NULL,
    fee_structure_id  BIGINT,
    description       VARCHAR(255)    NOT NULL,
    amount_due        DECIMAL(10, 2)  NOT NULL,
    amount_paid       DECIMAL(10, 2)  NOT NULL DEFAULT 0.00,
    due_date          DATE            NOT NULL,
    status            VARCHAR(20)     NOT NULL,       -- PENDING / PAID / PARTIALLY_PAID / OVERDUE
    version           BIGINT          NOT NULL DEFAULT 0,
    created_at        DATETIME(6)     NOT NULL,
    updated_at        DATETIME(6)     NOT NULL,
    PRIMARY KEY (id),
    -- a student gets each fee structure at most once (NULL structure = ad-hoc fee, not limited)
    CONSTRAINT uk_fees_student_structure UNIQUE (student_id, fee_structure_id),
    CONSTRAINT fk_fees_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_fees_structure FOREIGN KEY (fee_structure_id) REFERENCES fee_structures (id),
    CONSTRAINT chk_fees_amounts CHECK (amount_due > 0 AND amount_paid >= 0 AND amount_paid <= amount_due),
    INDEX idx_fees_student_status (student_id, status),
    INDEX idx_fees_status_due (status, due_date)
) ENGINE = InnoDB;

CREATE TABLE fee_payments (
    id               BIGINT          NOT NULL AUTO_INCREMENT,
    fee_id           BIGINT          NOT NULL,
    amount           DECIMAL(10, 2)  NOT NULL,
    payment_date     DATETIME(6)     NOT NULL,
    method           VARCHAR(20)     NOT NULL,
    transaction_ref  VARCHAR(50)     NOT NULL,
    receipt_number   VARCHAR(30)     NOT NULL,
    recorded_by      VARCHAR(50)     NOT NULL,
    remarks          VARCHAR(255),
    created_at       DATETIME(6)     NOT NULL,
    updated_at       DATETIME(6)     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_fee_payments_transaction UNIQUE (transaction_ref),
    CONSTRAINT uk_fee_payments_receipt UNIQUE (receipt_number),
    CONSTRAINT fk_fee_payments_fee FOREIGN KEY (fee_id) REFERENCES fees (id),
    CONSTRAINT chk_fee_payments_amount CHECK (amount > 0),
    INDEX idx_fee_payments_fee (fee_id),
    INDEX idx_fee_payments_date (payment_date)
) ENGINE = InnoDB;
