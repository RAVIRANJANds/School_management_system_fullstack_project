-- =====================================================================
-- V5: Transport - drivers, routes, buses, student allocations
-- =====================================================================

CREATE TABLE drivers (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    full_name        VARCHAR(100)  NOT NULL,
    license_number   VARCHAR(30)   NOT NULL,
    phone            VARCHAR(20)   NOT NULL,
    license_expiry   DATE          NOT NULL,
    address          VARCHAR(255),
    created_at       DATETIME(6)   NOT NULL,
    updated_at       DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_drivers_license UNIQUE (license_number)
) ENGINE = InnoDB;

CREATE TABLE bus_routes (
    id           BIGINT          NOT NULL AUTO_INCREMENT,
    route_code   VARCHAR(20)     NOT NULL,
    name         VARCHAR(100)    NOT NULL,
    start_point  VARCHAR(100)    NOT NULL,
    end_point    VARCHAR(100)    NOT NULL,
    stops        VARCHAR(1000),                       -- comma separated stop names
    monthly_fee  DECIMAL(10, 2)  NOT NULL,
    created_at   DATETIME(6)     NOT NULL,
    updated_at   DATETIME(6)     NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_bus_routes_code UNIQUE (route_code)
) ENGINE = InnoDB;

CREATE TABLE buses (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    registration_number  VARCHAR(20)  NOT NULL,
    model                VARCHAR(50),
    capacity             INT          NOT NULL,
    driver_id            BIGINT,                      -- One-to-One: unique below
    route_id             BIGINT,
    status               VARCHAR(20)  NOT NULL,
    created_at           DATETIME(6)  NOT NULL,
    updated_at           DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_buses_registration UNIQUE (registration_number),
    CONSTRAINT uk_buses_driver UNIQUE (driver_id),
    CONSTRAINT fk_buses_driver FOREIGN KEY (driver_id) REFERENCES drivers (id) ON DELETE SET NULL,
    CONSTRAINT fk_buses_route FOREIGN KEY (route_id) REFERENCES bus_routes (id) ON DELETE SET NULL,
    CONSTRAINT chk_buses_capacity CHECK (capacity > 0)
) ENGINE = InnoDB;

CREATE TABLE student_bus_allocations (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    student_id         BIGINT        NOT NULL,
    bus_id             BIGINT        NOT NULL,
    pickup_stop        VARCHAR(100),
    start_date         DATE          NOT NULL,
    end_date           DATE,
    active             BOOLEAN       NOT NULL DEFAULT TRUE,
    -- Same trick as book_issues: only one ACTIVE allocation per student
    -- (MySQL forbids ON DELETE CASCADE on a base column of a stored generated column)
    active_student_id  BIGINT GENERATED ALWAYS AS (IF(active, student_id, NULL)) STORED,
    created_at         DATETIME(6)   NOT NULL,
    updated_at         DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_student_bus_allocations_active UNIQUE (active_student_id),
    CONSTRAINT fk_allocations_student FOREIGN KEY (student_id) REFERENCES students (id),
    CONSTRAINT fk_allocations_bus FOREIGN KEY (bus_id) REFERENCES buses (id),
    INDEX idx_allocations_bus_active (bus_id, active),
    INDEX idx_allocations_student (student_id)
) ENGINE = InnoDB;
