CREATE TABLE IF NOT EXISTS fablepet_sanctuaries (
                                                    sanctuary_id BIGINT NOT NULL AUTO_INCREMENT,
                                                    owner_uuid CHAR(36) NOT NULL,
    world VARCHAR(64) NOT NULL,
    x DOUBLE NOT NULL,
    y DOUBLE NOT NULL,
    z DOUBLE NOT NULL,
    yaw FLOAT NOT NULL,
    pitch FLOAT NOT NULL,
    level INT NOT NULL,
    entity_uuid CHAR(36) NULL,
    removed_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (sanctuary_id),
    INDEX idx_sanctuaries_owner_uuid (owner_uuid),
    INDEX idx_sanctuaries_removed_at (removed_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_incubators (
                                                   sanctuary_id BIGINT NOT NULL,
                                                   state ENUM('EMPTY','WAIT_CONFIRM','INCUBATING','READY') NOT NULL DEFAULT 'EMPTY',
    egg_key VARCHAR(64) NULL,
    start_time TIMESTAMP NULL DEFAULT NULL,
    end_time TIMESTAMP NULL DEFAULT NULL,
    egg_entity_uuid CHAR(36) NULL,
    egg_mythic_id_used VARCHAR(128) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (sanctuary_id),
    CONSTRAINT fk_incubators_sanctuary
    FOREIGN KEY (sanctuary_id) REFERENCES fablepet_sanctuaries(sanctuary_id)
                                                            ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_pets (
                                             pet_id CHAR(36) NOT NULL,
    owner_uuid CHAR(36) NOT NULL,
    sanctuary_id BIGINT NULL,
    species_id VARCHAR(64) NOT NULL,
    star INT NOT NULL,
    personality_id VARCHAR(64) NOT NULL,
    utility_mountable BOOLEAN NOT NULL DEFAULT FALSE,
    utility_pickup BOOLEAN NOT NULL DEFAULT FALSE,
    status ENUM('ALIVE','DEAD') NOT NULL DEFAULT 'ALIVE',
    mode ENUM('RESIDENT_INACTIVE','RESIDENT_ACTIVE','COMPANION') NOT NULL DEFAULT 'RESIDENT_INACTIVE',
    level INT NULL,
    exp BIGINT NULL,
    hunger INT NOT NULL DEFAULT 100,
    dirt INT NOT NULL DEFAULT 0,
    mood VARCHAR(32) NOT NULL DEFAULT 'NEUTRAL',
    energy INT NOT NULL DEFAULT 100,
    last_decay_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (pet_id),
    INDEX idx_pets_owner_uuid (owner_uuid),
    INDEX idx_pets_sanctuary_id (sanctuary_id),
    CONSTRAINT fk_pets_sanctuary
    FOREIGN KEY (sanctuary_id) REFERENCES fablepet_sanctuaries(sanctuary_id)
                                                            ON DELETE SET NULL
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_pet_skills (
                                                   pet_id CHAR(36) NOT NULL,
    slot_index INT NOT NULL,
    skill_id VARCHAR(128) NOT NULL,
    skill_star INT NOT NULL,
    installed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (pet_id, slot_index),
    CONSTRAINT fk_pet_skills_pet
    FOREIGN KEY (pet_id) REFERENCES fablepet_pets(pet_id)
    ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_pet_equipment (
                                                      pet_id CHAR(36) NOT NULL,
    slot_type ENUM('COLLAR','CHARM','CORE','RUNE1','RUNE2') NOT NULL,
    item_key VARCHAR(64) NOT NULL,
    meta_json JSON NULL,
    PRIMARY KEY (pet_id, slot_type),
    CONSTRAINT fk_pet_equipment_pet
    FOREIGN KEY (pet_id) REFERENCES fablepet_pets(pet_id)
    ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_active_residents (
                                                         sanctuary_id BIGINT NOT NULL,
                                                         index_slot INT NOT NULL,
                                                         pet_id CHAR(36) NOT NULL,
    PRIMARY KEY (sanctuary_id, index_slot),
    INDEX idx_active_residents_pet_id (pet_id),
    CONSTRAINT fk_active_residents_sanctuary
    FOREIGN KEY (sanctuary_id) REFERENCES fablepet_sanctuaries(sanctuary_id)
    ON DELETE CASCADE,
    CONSTRAINT fk_active_residents_pet
    FOREIGN KEY (pet_id) REFERENCES fablepet_pets(pet_id)
    ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_player_companion (
                                                         owner_uuid CHAR(36) NOT NULL,
    pet_id CHAR(36) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (owner_uuid),
    INDEX idx_player_companion_pet_id (pet_id),
    CONSTRAINT fk_player_companion_pet
    FOREIGN KEY (pet_id) REFERENCES fablepet_pets(pet_id)
                                                            ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;CREATE TABLE IF NOT EXISTS fablepet_sanctuaries (
                                                                                                sanctuary_id BIGINT NOT NULL AUTO_INCREMENT,
                                                                                                owner_uuid CHAR(36) NOT NULL,
    world VARCHAR(64) NOT NULL,
    x DOUBLE NOT NULL,
    y DOUBLE NOT NULL,
    z DOUBLE NOT NULL,
    yaw FLOAT NOT NULL,
    pitch FLOAT NOT NULL,
    level INT NOT NULL,
    entity_uuid CHAR(36) NULL,
    removed_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (sanctuary_id),
    INDEX idx_sanctuaries_owner_uuid (owner_uuid),
    INDEX idx_sanctuaries_removed_at (removed_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_incubators (
                                                   sanctuary_id BIGINT NOT NULL,
                                                   state ENUM('EMPTY','WAIT_CONFIRM','INCUBATING','READY') NOT NULL DEFAULT 'EMPTY',
    egg_key VARCHAR(64) NULL,
    start_time TIMESTAMP NULL DEFAULT NULL,
    end_time TIMESTAMP NULL DEFAULT NULL,
    egg_entity_uuid CHAR(36) NULL,
    egg_mythic_id_used VARCHAR(128) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (sanctuary_id),
    CONSTRAINT fk_incubators_sanctuary
    FOREIGN KEY (sanctuary_id) REFERENCES fablepet_sanctuaries(sanctuary_id)
                                                            ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_pets (
                                             pet_id CHAR(36) NOT NULL,
    owner_uuid CHAR(36) NOT NULL,
    sanctuary_id BIGINT NULL,
    species_id VARCHAR(64) NOT NULL,
    star INT NOT NULL,
    personality_id VARCHAR(64) NOT NULL,
    utility_mountable BOOLEAN NOT NULL DEFAULT FALSE,
    utility_pickup BOOLEAN NOT NULL DEFAULT FALSE,
    status ENUM('ALIVE','DEAD') NOT NULL DEFAULT 'ALIVE',
    mode ENUM('RESIDENT_INACTIVE','RESIDENT_ACTIVE','COMPANION') NOT NULL DEFAULT 'RESIDENT_INACTIVE',
    level INT NULL,
    exp BIGINT NULL,
    hunger INT NOT NULL DEFAULT 100,
    dirt INT NOT NULL DEFAULT 0,
    mood VARCHAR(32) NOT NULL DEFAULT 'NEUTRAL',
    energy INT NOT NULL DEFAULT 100,
    last_decay_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (pet_id),
    INDEX idx_pets_owner_uuid (owner_uuid),
    INDEX idx_pets_sanctuary_id (sanctuary_id),
    CONSTRAINT fk_pets_sanctuary
    FOREIGN KEY (sanctuary_id) REFERENCES fablepet_sanctuaries(sanctuary_id)
                                                            ON DELETE SET NULL
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_pet_skills (
                                                   pet_id CHAR(36) NOT NULL,
    slot_index INT NOT NULL,
    skill_id VARCHAR(128) NOT NULL,
    skill_star INT NOT NULL,
    installed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (pet_id, slot_index),
    CONSTRAINT fk_pet_skills_pet
    FOREIGN KEY (pet_id) REFERENCES fablepet_pets(pet_id)
    ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_pet_equipment (
                                                      pet_id CHAR(36) NOT NULL,
    slot_type ENUM('COLLAR','CHARM','CORE','RUNE1','RUNE2') NOT NULL,
    item_key VARCHAR(64) NOT NULL,
    meta_json JSON NULL,
    PRIMARY KEY (pet_id, slot_type),
    CONSTRAINT fk_pet_equipment_pet
    FOREIGN KEY (pet_id) REFERENCES fablepet_pets(pet_id)
    ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_active_residents (
                                                         sanctuary_id BIGINT NOT NULL,
                                                         index_slot INT NOT NULL,
                                                         pet_id CHAR(36) NOT NULL,
    PRIMARY KEY (sanctuary_id, index_slot),
    INDEX idx_active_residents_pet_id (pet_id),
    CONSTRAINT fk_active_residents_sanctuary
    FOREIGN KEY (sanctuary_id) REFERENCES fablepet_sanctuaries(sanctuary_id)
    ON DELETE CASCADE,
    CONSTRAINT fk_active_residents_pet
    FOREIGN KEY (pet_id) REFERENCES fablepet_pets(pet_id)
    ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS fablepet_player_companion (
                                                         owner_uuid CHAR(36) NOT NULL,
    pet_id CHAR(36) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (owner_uuid),
    INDEX idx_player_companion_pet_id (pet_id),
    CONSTRAINT fk_player_companion_pet
    FOREIGN KEY (pet_id) REFERENCES fablepet_pets(pet_id)
                                                            ON DELETE CASCADE
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;