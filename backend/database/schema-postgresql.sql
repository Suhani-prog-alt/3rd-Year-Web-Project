-- PS09: AI Investor Pitch Arena - PostgreSQL-Compatible Database Schema

CREATE TABLE IF NOT EXISTS startups (
    id BIGSERIAL PRIMARY KEY,
    startup_name VARCHAR(200) NOT NULL,
    industry VARCHAR(150),
    description TEXT,
    business_model TEXT,
    target_market TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_startups_name ON startups (startup_name);

CREATE TABLE IF NOT EXISTS pitches (
    id BIGSERIAL PRIMARY KEY,
    startup_id BIGINT NOT NULL REFERENCES startups(id),
    problem_statement TEXT,
    proposed_solution TEXT,
    market_size NUMERIC(19, 2),
    revenue NUMERIC(19, 2),
    funding_requirement NUMERIC(19, 2),
    pre_money_valuation NUMERIC(19, 2),
    traction TEXT,
    team_details TEXT,
    extracted_text TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_pitches_startup_id ON pitches (startup_id);
CREATE INDEX IF NOT EXISTS idx_pitches_status ON pitches (status);

CREATE TABLE IF NOT EXISTS investor_personas (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE,
    specialization VARCHAR(200) NOT NULL,
    personality TEXT,
    evaluation_criteria TEXT
);
CREATE UNIQUE INDEX IF NOT EXISTS idx_investor_name ON investor_personas (name);

CREATE TABLE IF NOT EXISTS negotiation_sessions (
    id BIGSERIAL PRIMARY KEY,
    pitch_id BIGINT NOT NULL UNIQUE REFERENCES pitches(id),
    current_round INTEGER NOT NULL DEFAULT 1,
    current_investor_id BIGINT REFERENCES investor_personas(id),
    status VARCHAR(30) NOT NULL DEFAULT 'NEGOTIATION_ACTIVE',
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_neg_session_status ON negotiation_sessions (status);

CREATE TABLE IF NOT EXISTS negotiation_turns (
    id BIGSERIAL PRIMARY KEY,
    session_id BIGINT NOT NULL REFERENCES negotiation_sessions(id),
    investor_id BIGINT NOT NULL REFERENCES investor_personas(id),
    question TEXT NOT NULL,
    founder_response TEXT,
    turn_number INTEGER NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_neg_turns_session_turn UNIQUE (session_id, turn_number)
);
CREATE INDEX IF NOT EXISTS idx_neg_turns_session ON negotiation_turns (session_id);

CREATE TABLE IF NOT EXISTS offers (
    id BIGSERIAL PRIMARY KEY,
    pitch_id BIGINT NOT NULL REFERENCES pitches(id),
    investor_id BIGINT NOT NULL REFERENCES investor_personas(id),
    investment_amount NUMERIC(19, 2) NOT NULL,
    pre_money_valuation NUMERIC(19, 2) NOT NULL,
    post_money_valuation NUMERIC(19, 2) NOT NULL,
    equity_percentage NUMERIC(7, 4) NOT NULL,
    royalty_percentage NUMERIC(7, 4),
    royalty_cap NUMERIC(19, 2),
    royalty_duration VARCHAR(100),
    deadline TIMESTAMP NOT NULL,
    conditions TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    parent_offer_id BIGINT REFERENCES offers(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_offers_pitch ON offers (pitch_id);
CREATE INDEX IF NOT EXISTS idx_offers_investor ON offers (investor_id);
CREATE INDEX IF NOT EXISTS idx_offers_status ON offers (status);
CREATE INDEX IF NOT EXISTS idx_offers_parent ON offers (parent_offer_id);

CREATE TABLE IF NOT EXISTS offer_history (
    id BIGSERIAL PRIMARY KEY,
    offer_id BIGINT NOT NULL REFERENCES offers(id),
    previous_terms TEXT,
    new_terms TEXT NOT NULL,
    action VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_offer_history_offer ON offer_history (offer_id);
CREATE INDEX IF NOT EXISTS idx_offer_history_created ON offer_history (created_at);

CREATE TABLE IF NOT EXISTS investor_assessments (
    id BIGSERIAL PRIMARY KEY,
    pitch_id BIGINT NOT NULL REFERENCES pitches(id),
    investor_id BIGINT NOT NULL REFERENCES investor_personas(id),
    business_score NUMERIC(5, 2),
    market_score NUMERIC(5, 2),
    financial_score NUMERIC(5, 2),
    technology_score NUMERIC(5, 2),
    risk_score NUMERIC(5, 2),
    overall_score NUMERIC(5, 2),
    strengths TEXT,
    weaknesses TEXT,
    private_feedback TEXT,
    CONSTRAINT uk_assessment_pitch_investor UNIQUE (pitch_id, investor_id)
);
CREATE INDEX IF NOT EXISTS idx_assessment_pitch ON investor_assessments (pitch_id);

CREATE TABLE IF NOT EXISTS audience_votes (
    id BIGSERIAL PRIMARY KEY,
    pitch_id BIGINT NOT NULL REFERENCES pitches(id),
    participant_id VARCHAR(100) NOT NULL,
    vote VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_vote_pitch_participant UNIQUE (pitch_id, participant_id)
);
CREATE INDEX IF NOT EXISTS idx_vote_pitch ON audience_votes (pitch_id);

CREATE TABLE IF NOT EXISTS audience_feedback (
    id BIGSERIAL PRIMARY KEY,
    pitch_id BIGINT NOT NULL REFERENCES pitches(id),
    participant_id VARCHAR(100) NOT NULL,
    feedback TEXT NOT NULL,
    moderation_status VARCHAR(20) NOT NULL DEFAULT 'APPROVED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_feedback_pitch ON audience_feedback (pitch_id);
CREATE INDEX IF NOT EXISTS idx_feedback_status ON audience_feedback (moderation_status);

CREATE TABLE IF NOT EXISTS scorecards (
    id BIGSERIAL PRIMARY KEY,
    pitch_id BIGINT NOT NULL UNIQUE REFERENCES pitches(id),
    overall_score NUMERIC(5, 2),
    final_summary TEXT,
    generated_at TIMESTAMP NOT NULL
);
