-- btree_gist lets an exclusion constraint compare a UUID with "=" and a time range with "&&".
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE users (
    id            UUID PRIMARY KEY,
    name          VARCHAR(120) NOT NULL,
    email         VARCHAR(160) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(16)  NOT NULL CHECK (role IN ('CUSTOMER', 'STAFF', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX users_email_unique ON users (lower(email));

-- Who or what is booked: a barber, a dentist's chair, a table.
CREATE TABLE resources (
    id         UUID PRIMARY KEY,
    name       VARCHAR(120) NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE services (
    id               UUID PRIMARY KEY,
    name             VARCHAR(120) NOT NULL,
    duration_minutes INT          NOT NULL CHECK (duration_minutes BETWEEN 5 AND 480),
    price_cents      BIGINT       NOT NULL CHECK (price_cents >= 0),
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Weekly opening hours, in the business time zone. A day may have several windows (lunch break).
CREATE TABLE working_hours (
    id          BIGSERIAL PRIMARY KEY,
    resource_id UUID     NOT NULL REFERENCES resources (id) ON DELETE CASCADE,
    day_of_week SMALLINT NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    opens_at    TIME     NOT NULL,
    closes_at   TIME     NOT NULL,
    CONSTRAINT working_hours_valid_window CHECK (closes_at > opens_at)
);

CREATE INDEX working_hours_resource_idx ON working_hours (resource_id, day_of_week);

CREATE TABLE bookings (
    id          UUID PRIMARY KEY,
    customer_id UUID        NOT NULL REFERENCES users (id),
    resource_id UUID        NOT NULL REFERENCES resources (id),
    service_id  UUID        NOT NULL REFERENCES services (id),
    starts_at   TIMESTAMPTZ NOT NULL,
    ends_at     TIMESTAMPTZ NOT NULL,
    status      VARCHAR(16) NOT NULL
        CHECK (status IN ('PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
    note        VARCHAR(500),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    version     BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT bookings_valid_period CHECK (ends_at > starts_at),
    -- The guarantee against double booking: two bookings that still hold their slot can never
    -- overlap on the same resource, no matter how many requests arrive at the same time.
    -- "[)" makes back-to-back bookings (10:00-10:30 and 10:30-11:00) valid.
    CONSTRAINT bookings_no_overlap EXCLUDE USING gist (
        resource_id WITH =,
        tstzrange(starts_at, ends_at, '[)') WITH &&
    ) WHERE (status IN ('PENDING', 'CONFIRMED'))
);

CREATE INDEX bookings_customer_idx ON bookings (customer_id, starts_at DESC);
CREATE INDEX bookings_resource_day_idx ON bookings (resource_id, starts_at);
