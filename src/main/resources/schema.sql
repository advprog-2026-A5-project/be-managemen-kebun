CREATE TABLE IF NOT EXISTS kebun (
    code             VARCHAR(64) PRIMARY KEY,
    name             VARCHAR(255) NOT NULL,
    luas             DOUBLE PRECISION NOT NULL,
    coordinates_json TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS kebun_mandor (
    kebun_code VARCHAR(64) NOT NULL REFERENCES kebun (code) ON DELETE CASCADE,
    mandor_id  VARCHAR(128) NOT NULL,
    PRIMARY KEY (kebun_code, mandor_id)
);

CREATE TABLE IF NOT EXISTS kebun_supir (
    kebun_code VARCHAR(64) NOT NULL REFERENCES kebun (code) ON DELETE CASCADE,
    supir_id   VARCHAR(128) NOT NULL,
    PRIMARY KEY (kebun_code, supir_id)
);

-- One mandor per kebun, one kebun per mandor, one kebun per supir.
CREATE UNIQUE INDEX IF NOT EXISTS kebun_mandor_kebun_key ON kebun_mandor (kebun_code);
CREATE UNIQUE INDEX IF NOT EXISTS kebun_mandor_mandor_key ON kebun_mandor (mandor_id);
CREATE UNIQUE INDEX IF NOT EXISTS kebun_supir_supir_key ON kebun_supir (supir_id);
