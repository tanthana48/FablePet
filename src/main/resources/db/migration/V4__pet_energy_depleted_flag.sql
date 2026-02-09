ALTER TABLE fablepet_pets
  ADD COLUMN energy_depleted BOOLEAN NOT NULL DEFAULT FALSE AFTER energy;

CREATE INDEX idx_pets_mode ON fablepet_pets(mode);