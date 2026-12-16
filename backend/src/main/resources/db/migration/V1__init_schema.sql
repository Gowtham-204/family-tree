CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    preferred_language VARCHAR(10) NOT NULL DEFAULT 'en',
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uq_refresh_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_refresh_user ON refresh_tokens (user_id);

CREATE TABLE password_reset_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uq_pwd_reset_hash UNIQUE (token_hash),
    CONSTRAINT fk_pwd_reset_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE family_trees (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    created_by_user_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_tree_creator FOREIGN KEY (created_by_user_id) REFERENCES users(id)
);

CREATE TABLE tree_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tree_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL,
    linked_person_id BIGINT NULL,
    joined_at DATETIME(6) NOT NULL,
    CONSTRAINT uq_tree_member UNIQUE (tree_id, user_id),
    CONSTRAINT fk_member_tree FOREIGN KEY (tree_id) REFERENCES family_trees(id) ON DELETE CASCADE,
    CONSTRAINT fk_member_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_member_user ON tree_members (user_id);

CREATE TABLE people (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tree_id BIGINT NOT NULL,
    original_name VARCHAR(120) NOT NULL,
    localized_names_json TEXT NULL,
    gender VARCHAR(24) NOT NULL,
    date_of_birth DATE NULL,
    photo_filename VARCHAR(255) NULL,
    photo_content_type VARCHAR(50) NULL,
    notes VARCHAR(2000) NULL,
    created_by_user_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_person_tree FOREIGN KEY (tree_id) REFERENCES family_trees(id) ON DELETE CASCADE,
    CONSTRAINT fk_person_creator FOREIGN KEY (created_by_user_id) REFERENCES users(id)
);

CREATE INDEX idx_people_tree ON people (tree_id);

CREATE TABLE relationships (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tree_id BIGINT NOT NULL,
    person_a_id BIGINT NOT NULL,
    person_b_id BIGINT NOT NULL,
    relation_type VARCHAR(30) NOT NULL,
    created_by_user_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uq_relationship UNIQUE (tree_id, person_a_id, person_b_id, relation_type),
    CONSTRAINT fk_rel_tree FOREIGN KEY (tree_id) REFERENCES family_trees(id) ON DELETE CASCADE,
    CONSTRAINT fk_rel_person_a FOREIGN KEY (person_a_id) REFERENCES people(id) ON DELETE CASCADE,
    CONSTRAINT fk_rel_person_b FOREIGN KEY (person_b_id) REFERENCES people(id) ON DELETE CASCADE,
    CONSTRAINT fk_rel_creator FOREIGN KEY (created_by_user_id) REFERENCES users(id)
);

CREATE INDEX idx_rel_tree ON relationships (tree_id);

CREATE TABLE invite_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tree_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    role VARCHAR(20) NOT NULL,
    label VARCHAR(100) NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    use_count INT NOT NULL DEFAULT 0,
    created_by_user_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uq_invite_hash UNIQUE (token_hash),
    CONSTRAINT fk_invite_tree FOREIGN KEY (tree_id) REFERENCES family_trees(id) ON DELETE CASCADE,
    CONSTRAINT fk_invite_creator FOREIGN KEY (created_by_user_id) REFERENCES users(id)
);

CREATE INDEX idx_invite_tree ON invite_tokens (tree_id);

CREATE TABLE edit_proposals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tree_id BIGINT NOT NULL,
    person_id BIGINT NOT NULL,
    proposed_by_user_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    proposed_changes_json TEXT NOT NULL,
    reviewer_user_id BIGINT NULL,
    review_note VARCHAR(300) NULL,
    created_at DATETIME(6) NOT NULL,
    reviewed_at DATETIME(6) NULL,
    CONSTRAINT fk_prop_tree FOREIGN KEY (tree_id) REFERENCES family_trees(id) ON DELETE CASCADE,
    CONSTRAINT fk_prop_person FOREIGN KEY (person_id) REFERENCES people(id) ON DELETE CASCADE,
    CONSTRAINT fk_prop_proposer FOREIGN KEY (proposed_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_prop_reviewer FOREIGN KEY (reviewer_user_id) REFERENCES users(id)
);

CREATE INDEX idx_prop_tree_status ON edit_proposals (tree_id, status);

CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tree_id BIGINT NULL,
    actor_user_id BIGINT NULL,
    actor_email VARCHAR(254) NULL,
    action VARCHAR(60) NOT NULL,
    target_type VARCHAR(60) NULL,
    target_id VARCHAR(64) NULL,
    details VARCHAR(500) NULL,
    ip_address VARCHAR(64) NULL,
    created_at DATETIME(6) NOT NULL
);

CREATE INDEX idx_audit_tree_time ON audit_logs (tree_id, created_at);
CREATE INDEX idx_audit_actor ON audit_logs (actor_user_id, created_at);
