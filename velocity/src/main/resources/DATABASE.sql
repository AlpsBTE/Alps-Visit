CREATE TABLE IF NOT EXISTS visit_system_info
(
    id         INT          NOT NULL PRIMARY KEY,
    db_version INT          NOT NULL,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

INSERT IGNORE INTO visit_system_info (id, db_version) VALUES (1, 1);

CREATE TABLE IF NOT EXISTS visit_city
(
    id           INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(48)  NOT NULL,
    display_name VARCHAR(96)  NOT NULL,
    country      CHAR(2)      NOT NULL,
    region       VARCHAR(8)   NULL,
    main_warp_id INT          NULL,
    item         VARCHAR(128) NULL,
    CONSTRAINT uq_visit_city_name UNIQUE (name)
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS visit_warp
(
    id           INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(48)  NOT NULL,
    display_name VARCHAR(96)  NOT NULL,
    country      CHAR(2)      NOT NULL,
    region       VARCHAR(8)   NULL,
    city_id      INT          NULL,
    server       VARCHAR(64)  NOT NULL,
    world        VARCHAR(64)  NOT NULL,
    x            DOUBLE       NOT NULL,
    y            DOUBLE       NOT NULL,
    z            DOUBLE       NOT NULL,
    yaw          FLOAT        NOT NULL,
    pitch        FLOAT        NOT NULL,
    item         VARCHAR(128) NULL,
    created_by   CHAR(36)     NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_visit_warp_name UNIQUE (name),
    CONSTRAINT fk_visit_warp_city FOREIGN KEY (city_id) REFERENCES visit_city (id) ON DELETE SET NULL
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS visit_warp_alias
(
    alias   VARCHAR(48) NOT NULL PRIMARY KEY,
    warp_id INT         NOT NULL,
    CONSTRAINT fk_visit_warp_alias_warp FOREIGN KEY (warp_id) REFERENCES visit_warp (id) ON DELETE CASCADE
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS visit_home
(
    uuid       CHAR(36)    NOT NULL,
    name       VARCHAR(48) NOT NULL,
    server     VARCHAR(64) NOT NULL,
    world      VARCHAR(64) NOT NULL,
    x          DOUBLE      NOT NULL,
    y          DOUBLE      NOT NULL,
    z          DOUBLE      NOT NULL,
    yaw        FLOAT       NOT NULL,
    pitch      FLOAT       NOT NULL,
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (uuid, name)
) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
