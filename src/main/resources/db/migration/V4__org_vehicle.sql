-- Link vehicles to org (fleet) or an individual independent operator
-- Exactly one must be set; enforced at service layer (cross-DB FK not possible)
ALTER TABLE vehicles
    ADD COLUMN org_id        UUID,
    ADD COLUMN owner_user_id UUID;

CREATE INDEX idx_vehicles_org   ON vehicles(org_id)        WHERE org_id IS NOT NULL;
CREATE INDEX idx_vehicles_owner ON vehicles(owner_user_id) WHERE owner_user_id IS NOT NULL;
