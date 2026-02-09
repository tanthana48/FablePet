-- Ownerless + registration model:
-- - owner_uuid can be NULL (unregistered ownerless pets)
-- - registered controls whether pet appears in owner's pet list

ALTER TABLE fablepet_pets
    MODIFY owner_uuid CHAR(36) NULL;

ALTER TABLE fablepet_pets
    ADD COLUMN registered BOOLEAN NOT NULL DEFAULT FALSE AFTER owner_uuid;

CREATE INDEX idx_pets_owner_registered ON fablepet_pets(owner_uuid, registered);