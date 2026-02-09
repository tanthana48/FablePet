ALTER TABLE fablepet_pets
  ADD COLUMN skill_slots INT NOT NULL DEFAULT 0 AFTER utility_pickup,
  ADD COLUMN stats_json JSON NULL AFTER skill_slots;