ALTER TABLE claims ADD COLUMN claim_reference VARCHAR(20);
ALTER TABLE claims ADD COLUMN policy_number VARCHAR(40);
ALTER TABLE claims ADD COLUMN incident_date DATE;
ALTER TABLE claims ADD COLUMN deductible_amount DECIMAL(12, 2);
ALTER TABLE claims ADD COLUMN coverage_limit DECIMAL(12, 2);
ALTER TABLE claims ADD COLUMN approved_payout_amount DECIMAL(12, 2);

CREATE UNIQUE INDEX uk_claims_reference ON claims (claim_reference);
CREATE UNIQUE INDEX uk_claim_policy_incident_type ON claims (policy_number, incident_date, claim_type);

UPDATE claims
SET claim_status = CASE UPPER(claim_status)
    WHEN 'UNDER REVIEW' THEN 'UNDER_REVIEW'
    WHEN 'PARTIALLY APPROVED' THEN 'PARTIALLY_APPROVED'
    WHEN 'PENDING' THEN 'SUBMITTED'
    WHEN 'PROCESSED' THEN 'UNDER_REVIEW'
    WHEN 'SUBMITTED' THEN 'SUBMITTED'
    WHEN 'UNDER_REVIEW' THEN 'UNDER_REVIEW'
    WHEN 'APPROVED' THEN 'APPROVED'
    WHEN 'PARTIALLY_APPROVED' THEN 'PARTIALLY_APPROVED'
    WHEN 'REJECTED' THEN 'REJECTED'
    WHEN 'PAID' THEN 'PAID'
    ELSE 'SUBMITTED'
END;

CREATE TABLE claim_audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    claim_id BIGINT NOT NULL,
    from_status VARCHAR(30),
    to_status VARCHAR(30) NOT NULL,
    actor_username VARCHAR(50) NOT NULL,
    remarks VARCHAR(2000),
    created_at TIMESTAMP NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_audit_claim FOREIGN KEY (claim_id) REFERENCES claims (claim_id)
);

UPDATE claims
SET claim_reference = CONCAT('CLM-', COALESCE(YEAR(claim_date), YEAR(CURRENT_DATE)), '-', LPAD(claim_id, 4, '0')),
    policy_number = CONCAT('LEGACY-', claim_id),
    incident_date = CAST(claim_date AS DATE),
    deductible_amount = 0.00,
    coverage_limit = 100000.00
WHERE claim_reference IS NULL;

UPDATE claims
SET approved_payout_amount = LEAST(GREATEST(claim_amount - deductible_amount, 0), coverage_limit)
WHERE claim_status IN ('APPROVED', 'PARTIALLY_APPROVED');

INSERT INTO claim_audit_log (claim_id, from_status, to_status, actor_username, remarks, created_at)
SELECT c.claim_id, NULL, c.claim_status, COALESCE(u.username, 'system'), 'Existing claim history migrated',
       COALESCE(c.last_updated, CURRENT_TIMESTAMP)
FROM claims c
LEFT JOIN users u ON u.user_id = c.user_id;

CREATE INDEX idx_audit_claim_timestamp ON claim_audit_log (claim_id, created_at);
