-- Database structure. Every client-owned table has an organization_id column,
-- which is how data is linked to its organization (tenant).

CREATE TABLE IF NOT EXISTS organizations (
    id                        INTEGER PRIMARY KEY,
    name                      TEXT    NOT NULL,
    -- Phase III tenant setting: 1 = every order needs a passed final inspection
    final_inspection_required INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS customers (
    id              INTEGER PRIMARY KEY,
    organization_id INTEGER NOT NULL REFERENCES organizations(id),
    name            TEXT    NOT NULL,
    phone           TEXT
);

CREATE TABLE IF NOT EXISTS users (
    id              INTEGER PRIMARY KEY,
    organization_id INTEGER NOT NULL REFERENCES organizations(id),
    name            TEXT    NOT NULL,
    role            TEXT    NOT NULL CHECK (role IN ('EMPLOYEE', 'CUSTOMER')),
    customer_id     INTEGER REFERENCES customers(id),
    -- Phase III login data (the password is stored only as a salted PBKDF2 hash)
    username        TEXT UNIQUE,
    password_hash   TEXT
);

CREATE TABLE IF NOT EXISTS computers (
    id                INTEGER PRIMARY KEY,
    organization_id   INTEGER NOT NULL REFERENCES organizations(id),
    customer_id       INTEGER NOT NULL REFERENCES customers(id),
    model             TEXT    NOT NULL,
    ram_type          TEXT    NOT NULL,
    storage_interface TEXT    NOT NULL
);

-- The fault catalog is shared by all organizations (it is reference data, not client data).
CREATE TABLE IF NOT EXISTS faults (
    id                        INTEGER PRIMARY KEY,
    name                      TEXT    NOT NULL,
    required_part_category    TEXT    CHECK (required_part_category IN ('RAM', 'STORAGE', 'GENERAL')),
    final_inspection_required INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS parts (
    id              INTEGER PRIMARY KEY,
    organization_id INTEGER NOT NULL REFERENCES organizations(id),
    name            TEXT    NOT NULL,
    category        TEXT    NOT NULL CHECK (category IN ('RAM', 'STORAGE', 'GENERAL')),
    spec            TEXT,
    stock           INTEGER NOT NULL CHECK (stock >= 0)
);

CREATE TABLE IF NOT EXISTS orders (
    id                      INTEGER PRIMARY KEY,
    organization_id         INTEGER NOT NULL REFERENCES organizations(id),
    customer_id             INTEGER NOT NULL REFERENCES customers(id),
    computer_id             INTEGER NOT NULL REFERENCES computers(id),
    fault_id                INTEGER REFERENCES faults(id),
    part_id                 INTEGER REFERENCES parts(id),
    status                  TEXT    NOT NULL,
    final_inspection_passed INTEGER,
    published_note          TEXT
);

CREATE TABLE IF NOT EXISTS repair_work (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id    INTEGER NOT NULL REFERENCES orders(id),
    description TEXT    NOT NULL,
    done        INTEGER NOT NULL DEFAULT 0
);
