CREATE TABLE schema_history (
    version INT NOT NULL,
    step INT NOT NULL,
    description VARCHAR(128) NOT NULL,
    checksum CHAR(64) NOT NULL,
    state VARCHAR(8) NOT NULL CHECK (state IN ('STARTED','DONE')),
    started_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    applied_at DATETIME(6),
    PRIMARY KEY (version, step)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_bin;
