CREATE TABLE users (
    user_id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(255),
    password_hash VARCHAR(255),
    email VARCHAR(255),
    user_role VARCHAR(255),
    created_at TIMESTAMP NULL,
    updated_at TIMESTAMP NULL,
    last_login TIMESTAMP NULL,
    status VARCHAR(255),
    PRIMARY KEY (user_id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE claims (
    claim_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NULL,
    claim_date TIMESTAMP NULL,
    claim_amount DOUBLE NULL,
    email_id VARCHAR(255),
    claim_type VARCHAR(255),
    description VARCHAR(2000),
    claim_status VARCHAR(255),
    review_note VARCHAR(2000),
    last_updated TIMESTAMP NULL,
    PRIMARY KEY (claim_id),
    CONSTRAINT fk_claims_user FOREIGN KEY (user_id) REFERENCES users (user_id)
);

CREATE INDEX idx_claims_status ON claims (claim_status);
CREATE INDEX idx_claims_user_date ON claims (user_id, claim_date);

CREATE TABLE claim_reports (
    id BIGINT NOT NULL AUTO_INCREMENT,
    status VARCHAR(255),
    total_claims BIGINT,
    total_amount DOUBLE,
    report_date TIMESTAMP NULL,
    PRIMARY KEY (id)
);

CREATE TABLE claims_summaries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    report_generated TIMESTAMP NULL,
    number_of_claims INT,
    total_amount DOUBLE,
    PRIMARY KEY (id)
);

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT,
    message VARCHAR(255),
    created_at TIMESTAMP NULL,
    PRIMARY KEY (id)
);
