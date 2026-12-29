-- =====================================================================
-- VoicePoint – Smart Feedback & Management Portal
-- MySQL 8 Normalized Database Schema: voicepoint_db
-- =====================================================================
 
CREATE DATABASE IF NOT EXISTS voicepoint_db 
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci; 
 
USE voicepoint_db;  

-- 1. departments
CREATE TABLE IF NOT EXISTS departments (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    code VARCHAR(32) NOT NULL,
    description VARCHAR(500) NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_departments_name UNIQUE (name),
    CONSTRAINT uk_departments_code UNIQUE (code),
    INDEX idx_departments_active (is_active)
) ENGINE=InnoDB;

-- 2. users
CREATE TABLE IF NOT EXISTS users (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(190) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role ENUM('USER', 'STAFF', 'ADMIN') NOT NULL DEFAULT 'USER',
    phone VARCHAR(40) NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE, 
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role_active (role, is_active)
) ENGINE=InnoDB;

-- 3. staff_profiles
CREATE TABLE IF NOT EXISTS staff_profiles (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NOT NULL,
    department_id BIGINT UNSIGNED NOT NULL,
    employee_code VARCHAR(50) NOT NULL,
    job_title VARCHAR(120) NOT NULL,
    can_view_department_feedback BOOLEAN NOT NULL DEFAULT TRUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_staff_user UNIQUE (user_id),
    CONSTRAINT uk_staff_employee_code UNIQUE (employee_code),
    CONSTRAINT fk_staff_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_staff_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_staff_department_active (department_id, is_active)
) ENGINE=InnoDB;

-- 4. feedback_categories
CREATE TABLE IF NOT EXISTS feedback_categories (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(400) NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_categories_name UNIQUE (name),
    INDEX idx_categories_active (is_active)
) ENGINE=InnoDB;

-- 5. feedback_types
CREATE TABLE IF NOT EXISTS feedback_types (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(400) NULL,
    default_confidential BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_feedback_types_name UNIQUE (name),
    INDEX idx_feedback_types_active (is_active)
) ENGINE=InnoDB;

-- 6. feedback
-- Privacy guarantee:
--   For ANONYMOUS submissions, submitted_by_user_id MUST remain NULL.
--   No IP address, email, or user account link is stored on anonymous records.
--   tracking_secret_hash stores a BCrypt hash of the random tracking secret.
CREATE TABLE IF NOT EXISTS feedback (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    feedback_type_id BIGINT UNSIGNED NOT NULL,
    category_id BIGINT UNSIGNED NOT NULL,
    department_id BIGINT UNSIGNED NOT NULL,
    target_staff_user_id BIGINT UNSIGNED NULL,
    submitted_by_user_id BIGINT UNSIGNED NULL,
    submission_mode ENUM('ANONYMOUS', 'IDENTIFIED', 'CONFIDENTIAL') NOT NULL DEFAULT 'IDENTIFIED',
    visibility ENUM('DEPARTMENT_ONLY', 'SPECIFIC_STAFF_ONLY', 'ADMIN_ONLY') NOT NULL DEFAULT 'DEPARTMENT_ONLY',
    status ENUM(
        'SUBMITTED',
        'UNDER_REVIEW',
        'IN_PROGRESS',
        'WAITING_FOR_RESPONSE',
        'RESOLVED',
        'REJECTED',
        'REOPENED'
    ) NOT NULL DEFAULT 'SUBMITTED',
    priority ENUM('LOW', 'MEDIUM', 'HIGH', 'URGENT') NOT NULL DEFAULT 'MEDIUM',
    rating TINYINT UNSIGNED NULL,
    resolution_notes TEXT NULL,
    tracking_code VARCHAR(32) NULL,
    tracking_secret_hash VARCHAR(100) NULL,
    resolved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_feedback_rating CHECK (rating IS NULL OR (rating >= 1 AND rating <= 5)),
    CONSTRAINT uk_feedback_tracking_code UNIQUE (tracking_code),
    CONSTRAINT fk_feedback_type FOREIGN KEY (feedback_type_id) REFERENCES feedback_types (id) ON DELETE RESTRICT,
    CONSTRAINT fk_feedback_category FOREIGN KEY (category_id) REFERENCES feedback_categories (id) ON DELETE RESTRICT,
    CONSTRAINT fk_feedback_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT fk_feedback_target_staff FOREIGN KEY (target_staff_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_feedback_submitter FOREIGN KEY (submitted_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_feedback_status_priority (status, priority),
    INDEX idx_feedback_mode_visibility (submission_mode, visibility),
    INDEX idx_feedback_department (department_id),
    INDEX idx_feedback_submitter (submitted_by_user_id),
    INDEX idx_feedback_created_at (created_at)
) ENGINE=InnoDB;

-- 7. feedback_assignments
CREATE TABLE IF NOT EXISTS feedback_assignments (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    feedback_id BIGINT UNSIGNED NOT NULL,
    assigned_to_user_id BIGINT UNSIGNED NOT NULL,
    assigned_by_user_id BIGINT UNSIGNED NOT NULL,
    assignment_notes VARCHAR(500) NULL,
    is_current BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_assignment_feedback FOREIGN KEY (feedback_id) REFERENCES feedback (id) ON DELETE CASCADE,
    CONSTRAINT fk_assignment_staff FOREIGN KEY (assigned_to_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_assignment_admin FOREIGN KEY (assigned_by_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    INDEX idx_assignment_feedback_current (feedback_id, is_current),
    INDEX idx_assignment_staff_current (assigned_to_user_id, is_current)
) ENGINE=InnoDB;

-- 8. feedback_responses
CREATE TABLE IF NOT EXISTS feedback_responses (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    feedback_id BIGINT UNSIGNED NOT NULL,
    responder_user_id BIGINT UNSIGNED NOT NULL,
    message TEXT NOT NULL,
    is_internal_note BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_response_feedback FOREIGN KEY (feedback_id) REFERENCES feedback (id) ON DELETE CASCADE,
    CONSTRAINT fk_response_user FOREIGN KEY (responder_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    INDEX idx_response_feedback_created (feedback_id, created_at)
) ENGINE=InnoDB;

-- 9. feedback_history
-- actor_user_id is nullable for anonymous user actions (e.g. initial anonymous submission).
CREATE TABLE IF NOT EXISTS feedback_history (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    feedback_id BIGINT UNSIGNED NOT NULL,
    actor_user_id BIGINT UNSIGNED NULL,
    action VARCHAR(80) NOT NULL,
    old_value VARCHAR(120) NULL,
    new_value VARCHAR(120) NULL,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_feedback FOREIGN KEY (feedback_id) REFERENCES feedback (id) ON DELETE CASCADE,
    CONSTRAINT fk_history_actor FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_history_feedback_created (feedback_id, created_at)
) ENGINE=InnoDB;

-- 10. notifications
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    recipient_user_id BIGINT UNSIGNED NOT NULL,
    feedback_id BIGINT UNSIGNED NULL,
    title VARCHAR(180) NOT NULL,
    message VARCHAR(500) NOT NULL,
    type VARCHAR(50) NOT NULL DEFAULT 'INFO',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_recipient FOREIGN KEY (recipient_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_notification_feedback FOREIGN KEY (feedback_id) REFERENCES feedback (id) ON DELETE SET NULL,
    INDEX idx_notification_recipient_read (recipient_user_id, is_read, created_at)
) ENGINE=InnoDB;

-- =====================================================================
-- Safe Reference Catalog Seed Data (Non-secret)
-- =====================================================================

INSERT IGNORE INTO departments (name, code, description) VALUES
  ('Human Resources', 'HR', 'Employee relations, workplace culture, hiring, and benefits.'),
  ('IT Support', 'IT', 'Hardware, software, access management, and internal systems.'),
  ('Facilities', 'FAC', 'Workspace maintenance, physical security, and building operations.'),
  ('Finance', 'FIN', 'Payroll inquiries, reimbursements, procurement, and budgets.'),
  ('Operations', 'OPS', 'Daily service delivery, workflows, and cross-team coordination.'),
  ('Customer Service', 'CS', 'Client experience, support escalations, and service quality.');

INSERT IGNORE INTO feedback_categories (name, description) VALUES
  ('Workplace Culture', 'Collaboration, inclusivity, and team environment feedback.'),
  ('Technical Issue', 'Software outages, hardware faults, or access requests.'),
  ('Process Improvement', 'Proposals to simplify workflows and reduce delays.'),
  ('Safety & Compliance', 'Physical safety, policy adherence, and ethics reports.'),
  ('Compensation & Benefits', 'Payroll, leave policies, and benefit programs.'),
  ('Service Quality', 'Response speed, quality of support, and delivery standards.');

INSERT IGNORE INTO feedback_types (name, description, default_confidential) VALUES
  ('Complaint', 'Report an issue, service gap, or negative experience.', FALSE),
  ('Suggestion', 'Propose an idea or improvement for teams or facilities.', FALSE),
  ('Appreciation', 'Recognize great work from a staff member or department.', FALSE),
  ('General Feedback', 'Share observations, thoughts, or routine feedback.', FALSE),
  ('Service Request', 'Request operational help or internal action.', FALSE),
  ('Confidential Report', 'Sensitive report visible strictly to Admin accounts.', TRUE);

-- =====================================================================
-- Account Seeding Note
-- =====================================================================
-- Production and demo user passwords are NOT hardcoded in SQL.
-- Configure VOICEPOINT_ADMIN_EMAIL / VOICEPOINT_ADMIN_PASSWORD in your
-- environment variables before launching the Spring Boot backend so
-- DataInitializer creates the BCrypt-hashed Admin account securely.
