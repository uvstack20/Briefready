CREATE TABLE projects (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_name VARCHAR(200) NOT NULL,
    original_request MEDIUMTEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    analyzer_version VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_projects_status CHECK (status IN ('DRAFT', 'IN_REVIEW', 'FINALISED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_projects_created_at ON projects (created_at);

CREATE TABLE requirement_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    category VARCHAR(40) NOT NULL,
    label VARCHAR(100) NOT NULL,
    status VARCHAR(12) NOT NULL,
    detail TEXT,
    source_quote TEXT NULL,
    start_index INT NULL,
    end_index INT NULL,
    sort_order INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_requirement_items_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT chk_requirement_items_status CHECK (status IN ('CONFIRMED', 'UNCLEAR', 'MISSING'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_requirement_items_project_id ON requirement_items (project_id);

CREATE TABLE vague_term_flags (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    term VARCHAR(60) NOT NULL,
    source_quote TEXT NOT NULL,
    start_index INT NOT NULL,
    end_index INT NOT NULL,
    why_it_matters VARCHAR(300),
    PRIMARY KEY (id),
    CONSTRAINT fk_vague_term_flags_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_vague_term_flags_project_id ON vague_term_flags (project_id);

CREATE TABLE briefs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    version INT NOT NULL,
    content MEDIUMTEXT NOT NULL,
    fields_json JSON NOT NULL,
    edited_by_user BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_briefs_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT uq_briefs_project_version UNIQUE (project_id, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_briefs_project_id ON briefs (project_id);

CREATE TABLE deliverables (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    item_text VARCHAR(500) NOT NULL,
    source_quote TEXT NULL,
    source VARCHAR(10) NOT NULL,
    is_complete BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INT NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_deliverables_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT chk_deliverables_source CHECK (source IN ('ANALYSIS', 'USER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_deliverables_project_id ON deliverables (project_id);

CREATE TABLE client_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    priority TINYINT NOT NULL,
    category VARCHAR(40),
    question_text VARCHAR(500) NOT NULL,
    answer_text TEXT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'OPEN',
    sort_order INT NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_client_questions_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT chk_client_questions_status CHECK (status IN ('OPEN', 'ANSWERED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_client_questions_project_id ON client_questions (project_id);
