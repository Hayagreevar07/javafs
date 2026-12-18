-- Crewova MySQL 8 Database Schema
CREATE DATABASE IF NOT EXISTS crewova;
USE crewova;

CREATE TABLE IF NOT EXISTS user_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS freelancer_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    headline VARCHAR(255) NOT NULL,
    experience_level VARCHAR(32) NOT NULL,
    years_experience INT DEFAULT 0,
    hourly_rate DECIMAL(10,2) NOT NULL,
    monthly_rate DECIMAL(10,2) DEFAULT 3500.00,
    project_rate DECIMAL(10,2) DEFAULT 1400.00,
    preferred_billing_model VARCHAR(32) NOT NULL DEFAULT 'HOURLY',
    max_concurrent_tasks INT DEFAULT 3,
    weekly_capacity_hours INT DEFAULT 30,
    allocated_hours INT DEFAULT 0,
    availability_status VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE',
    rating DOUBLE DEFAULT 4.5,
    completed_tasks_count INT DEFAULT 0,
    CONSTRAINT fk_freelancer_user FOREIGN KEY (user_id) REFERENCES user_accounts(id)
);

CREATE TABLE IF NOT EXISTS freelancer_skills (
    freelancer_id BIGINT NOT NULL,
    skill_name VARCHAR(100) NOT NULL,
    CONSTRAINT fk_skill_freelancer FOREIGN KEY (freelancer_id) REFERENCES freelancer_profiles(id)
);

CREATE TABLE IF NOT EXISTS project_templates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    category VARCHAR(100) NOT NULL,
    description VARCHAR(1000),
    default_duration_days INT DEFAULT 21
);

CREATE TABLE IF NOT EXISTS template_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    template_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    description VARCHAR(500),
    required_skill VARCHAR(100) NOT NULL,
    estimated_hours INT NOT NULL,
    task_level VARCHAR(32) NOT NULL DEFAULT 'MEDIUM',
    capacity_size VARCHAR(32) NOT NULL DEFAULT 'MEDIUM',
    beginner_friendly BOOLEAN DEFAULT FALSE,
    depends_on_order_index INT NULL,
    order_index INT NOT NULL,
    CONSTRAINT fk_tpl_task_template FOREIGN KEY (template_id) REFERENCES project_templates(id)
);

CREATE TABLE IF NOT EXISTS projects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description VARCHAR(1500),
    client_id BIGINT NOT NULL,
    template_id BIGINT NULL,
    budget DECIMAL(12,2) NOT NULL,
    remaining_budget DECIMAL(12,2),
    estimated_cost DECIMAL(12,2),
    deadline DATE NOT NULL,
    estimated_completion_date DATE,
    payment_model VARCHAR(32) NOT NULL DEFAULT 'HOURLY',
    status VARCHAR(32) NOT NULL,
    member_approval_status VARCHAR(32) NOT NULL DEFAULT 'PENDING_MEMBER',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_project_client FOREIGN KEY (client_id) REFERENCES user_accounts(id)
);

CREATE TABLE IF NOT EXISTS project_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    description VARCHAR(500),
    required_skill VARCHAR(100) NOT NULL,
    estimated_hours INT NOT NULL,
    task_level VARCHAR(32) NOT NULL DEFAULT 'MEDIUM',
    capacity_size VARCHAR(32) NOT NULL DEFAULT 'MEDIUM',
    estimated_cost DECIMAL(10,2),
    beginner_friendly BOOLEAN DEFAULT FALSE,
    depends_on_task_id BIGINT NULL,
    freelancer_id BIGINT NULL,
    status VARCHAR(32) NOT NULL,
    member_approval_status VARCHAR(32) NOT NULL DEFAULT 'PENDING_MEMBER',
    progress_percent INT DEFAULT 0,
    deliverable_notes VARCHAR(1000),
    client_feedback VARCHAR(1000),
    client_rating INT NULL,
    single_point_of_failure BOOLEAN DEFAULT FALSE,
    order_index INT NOT NULL,
    CONSTRAINT fk_task_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_task_freelancer FOREIGN KEY (freelancer_id) REFERENCES freelancer_profiles(id)
);

CREATE TABLE IF NOT EXISTS recovery_plans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    withdrawn_freelancer_id BIGINT NOT NULL,
    strategy VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    member_approval_status VARCHAR(32) NOT NULL DEFAULT 'PENDING_MEMBER',
    revised_total_cost DECIMAL(12,2),
    manual_baseline_cost DECIMAL(12,2),
    cost_savings_vs_manual DECIMAL(12,2),
    revised_completion_date DATE,
    manual_baseline_completion_date DATE,
    days_saved_vs_manual INT DEFAULT 0,
    summary VARCHAR(1500),
    reassignments_json TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_recovery_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_recovery_freelancer FOREIGN KEY (withdrawn_freelancer_id) REFERENCES freelancer_profiles(id)
);

CREATE TABLE IF NOT EXISTS chat_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    sender_role VARCHAR(32) NOT NULL,
    message VARCHAR(2000) NOT NULL,
    sent_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_chat_sender FOREIGN KEY (sender_id) REFERENCES user_accounts(id)
);

CREATE TABLE IF NOT EXISTS project_applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    task_id BIGINT NULL,
    applicant_id BIGINT NOT NULL,
    cover_note VARCHAR(1500),
    proposed_rate DECIMAL(10,2),
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    company_note VARCHAR(500),
    applied_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_app_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_app_task FOREIGN KEY (task_id) REFERENCES project_tasks(id),
    CONSTRAINT fk_app_applicant FOREIGN KEY (applicant_id) REFERENCES freelancer_profiles(id)
);
