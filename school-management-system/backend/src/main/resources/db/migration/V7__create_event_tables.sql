-- =====================================================================
-- V7: Event infrastructure - transactional outbox, audit log, notifications
-- =====================================================================

-- Transactional outbox: business row + outbox row are written in ONE transaction.
-- A scheduled publisher later sends PENDING rows to Kafka.
CREATE TABLE outbox_events (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    event_id        VARCHAR(36)   NOT NULL,
    aggregate_type  VARCHAR(50)   NOT NULL,
    aggregate_id    VARCHAR(50)   NOT NULL,
    event_type      VARCHAR(50)   NOT NULL,
    topic           VARCHAR(100)  NOT NULL,
    payload_type    VARCHAR(200)  NOT NULL,           -- Java class of the event (to rebuild it)
    payload         TEXT          NOT NULL,           -- event serialized as JSON
    status          VARCHAR(20)   NOT NULL,           -- PENDING / PUBLISHED / FAILED
    attempts        INT           NOT NULL DEFAULT 0,
    last_error      VARCHAR(500),
    published_at    DATETIME(6),
    created_at      DATETIME(6)   NOT NULL,
    updated_at      DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_outbox_events_event_id UNIQUE (event_id),
    INDEX idx_outbox_events_status_created (status, created_at)
) ENGINE = InnoDB;

-- Written by the Kafka audit consumer. event_id is unique so that
-- re-delivered messages are ignored (idempotent consumer).
CREATE TABLE audit_logs (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    event_id      VARCHAR(36)   NOT NULL,
    event_type    VARCHAR(50)   NOT NULL,
    entity_type   VARCHAR(50)   NOT NULL,
    entity_id     VARCHAR(50)   NOT NULL,
    source_topic  VARCHAR(100)  NOT NULL,
    details       TEXT          NOT NULL,
    created_at    DATETIME(6)   NOT NULL,
    updated_at    DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_audit_logs_event_id UNIQUE (event_id),
    INDEX idx_audit_logs_event_type (event_type),
    INDEX idx_audit_logs_created (created_at)
) ENGINE = InnoDB;

-- Written by the Kafka notification consumer
CREATE TABLE notifications (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    event_id        VARCHAR(36)   NOT NULL,
    recipient_type  VARCHAR(20)   NOT NULL,           -- STUDENT / STAFF
    recipient_id    BIGINT,                           -- student id when recipient_type = STUDENT
    title           VARCHAR(150)  NOT NULL,
    message         VARCHAR(500)  NOT NULL,
    is_read         BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at      DATETIME(6)   NOT NULL,
    updated_at      DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_notifications_event_recipient UNIQUE (event_id, recipient_type),
    INDEX idx_notifications_recipient (recipient_type, recipient_id, is_read)
) ENGINE = InnoDB;
