CREATE EXTENSION IF NOT EXISTS pgcrypto;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'booking_status') THEN
        CREATE TYPE booking_status AS ENUM ('CREATED', 'CONFIRMED', 'COMPLETED', 'CANCELLED');
    END IF;
END
$$;

CREATE TABLE IF NOT EXISTS visitor (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    last_name VARCHAR(255) NOT NULL,
    patronymic VARCHAR(255),
    birth_date DATE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS exhibitions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    photo_url TEXT,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    hall_number INTEGER NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_exhibition_dates CHECK (end_date >= start_date),
    CONSTRAINT chk_hall_number CHECK (hall_number > 0)
);

ALTER TABLE exhibitions ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE exhibitions ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS booking (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_visitor BIGINT NOT NULL REFERENCES visitor(id) ON DELETE CASCADE,
    id_exhibition BIGINT NOT NULL REFERENCES exhibitions(id) ON DELETE CASCADE,
    visit_date DATE NOT NULL,
    status booking_status NOT NULL,
    price DOUBLE PRECISION,
    public_id UUID NOT NULL DEFAULT gen_random_uuid(),
    booking_code VARCHAR(40) NOT NULL,
    paid BOOLEAN NOT NULL DEFAULT FALSE,
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    archived BOOLEAN NOT NULL DEFAULT FALSE
);

ALTER TABLE booking ADD COLUMN IF NOT EXISTS public_id UUID DEFAULT gen_random_uuid();
ALTER TABLE booking ADD COLUMN IF NOT EXISTS booking_code VARCHAR(40);
ALTER TABLE booking ADD COLUMN IF NOT EXISTS paid BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE booking ADD COLUMN IF NOT EXISTS priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL';
ALTER TABLE booking ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE booking ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE booking ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE booking ADD COLUMN IF NOT EXISTS archived BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE booking SET public_id = gen_random_uuid() WHERE public_id IS NULL;
UPDATE booking SET booking_code = 'BKG-LEGACY-' || id WHERE booking_code IS NULL;
UPDATE booking SET paid = TRUE WHERE price IS NOT NULL AND status IN ('CONFIRMED', 'COMPLETED');
UPDATE booking
SET priority = CASE
    WHEN status IN ('COMPLETED', 'CANCELLED') THEN 'NORMAL'
    WHEN visit_date < CURRENT_DATE THEN 'OVERDUE'
    WHEN visit_date <= CURRENT_DATE + 7 THEN 'UPCOMING'
    ELSE 'NORMAL'
END;

ALTER TABLE booking ALTER COLUMN public_id SET NOT NULL;
ALTER TABLE booking ALTER COLUMN booking_code SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_booking_public_id ON booking(public_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_booking_code ON booking(booking_code);
CREATE INDEX IF NOT EXISTS idx_booking_visitor ON booking(id_visitor);
CREATE INDEX IF NOT EXISTS idx_booking_exhibition ON booking(id_exhibition);
CREATE INDEX IF NOT EXISTS idx_booking_status ON booking(status);
CREATE INDEX IF NOT EXISTS idx_booking_visit_date ON booking(visit_date);
CREATE INDEX IF NOT EXISTS idx_booking_archived ON booking(archived);

CREATE TABLE IF NOT EXISTS booking_tags (
    booking_id BIGINT NOT NULL REFERENCES booking(id) ON DELETE CASCADE,
    tag VARCHAR(40) NOT NULL,
    PRIMARY KEY (booking_id, tag)
);

CREATE INDEX IF NOT EXISTS idx_booking_tags_tag ON booking_tags(tag);

CREATE TABLE IF NOT EXISTS booking_note (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES booking(id) ON DELETE CASCADE,
    text VARCHAR(2000) NOT NULL,
    author VARCHAR(255) NOT NULL,
    pinned BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_booking_note_booking ON booking_note(booking_id);

CREATE TABLE IF NOT EXISTS user_account (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    password_change_required BOOLEAN NOT NULL DEFAULT TRUE,
    failed_login_attempts INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL REFERENCES user_account(id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL,
    PRIMARY KEY (user_id, role),
    CONSTRAINT chk_user_role CHECK (role IN ('VIEWER', 'EDITOR', 'ADMIN'))
);

CREATE TABLE IF NOT EXISTS refresh_session (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES user_account(id) ON DELETE CASCADE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_refresh_session_user ON refresh_session(user_id);

CREATE TABLE IF NOT EXISTS audit_event (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username VARCHAR(255),
    event_type VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100),
    entity_id UUID,
    description VARCHAR(1000) NOT NULL,
    correlation_id VARCHAR(100),
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_created_at ON audit_event(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_username ON audit_event(username);
