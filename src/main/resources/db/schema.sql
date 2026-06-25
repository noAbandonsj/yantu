CREATE DATABASE IF NOT EXISTS yantu_assistant
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE yantu_assistant;

CREATE TABLE app_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(30) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  nickname VARCHAR(50) NOT NULL,
  email VARCHAR(100) NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  last_login_time DATETIME NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_username (username),
  UNIQUE KEY uk_user_email (email),
  CONSTRAINT ck_user_role CHECK (role IN ('STUDENT','ADMIN')),
  CONSTRAINT ck_user_status CHECK (status IN ('ACTIVE','DISABLED'))
) ENGINE=InnoDB;

CREATE TABLE study_plan (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  plan_name VARCHAR(100) NOT NULL,
  subject VARCHAR(30) NOT NULL,
  target_minutes_per_day INT NOT NULL,
  start_date DATE NOT NULL,
  target_date DATE NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  remark VARCHAR(500) NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_plan_user FOREIGN KEY (user_id) REFERENCES app_user(id),
  CONSTRAINT ck_plan_minutes CHECK (target_minutes_per_day BETWEEN 1 AND 1440),
  CONSTRAINT ck_plan_dates CHECK (start_date <= target_date),
  CONSTRAINT ck_plan_status CHECK (status IN ('ACTIVE','PAUSED','COMPLETED')),
  KEY idx_plan_user_status (user_id, status),
  KEY idx_plan_user_dates (user_id, start_date, target_date)
) ENGINE=InnoDB;

CREATE TABLE study_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  plan_id BIGINT NULL,
  subject VARCHAR(30) NOT NULL,
  record_type VARCHAR(20) NOT NULL,
  status VARCHAR(20) NOT NULL,
  planned_minutes INT NULL,
  start_time DATETIME NOT NULL,
  end_time DATETIME NULL,
  duration_minutes INT NULL,
  note VARCHAR(500) NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_record_user FOREIGN KEY (user_id) REFERENCES app_user(id),
  CONSTRAINT fk_record_plan FOREIGN KEY (plan_id) REFERENCES study_plan(id) ON DELETE SET NULL,
  CONSTRAINT ck_record_type CHECK (record_type IN ('POMODORO','MANUAL')),
  CONSTRAINT ck_record_status CHECK (status IN ('RUNNING','COMPLETED','CANCELLED')),
  CONSTRAINT ck_record_planned CHECK (planned_minutes IS NULL OR planned_minutes BETWEEN 1 AND 180),
  CONSTRAINT ck_record_duration CHECK (duration_minutes IS NULL OR duration_minutes BETWEEN 0 AND 720),
  KEY idx_record_user_status (user_id, status),
  KEY idx_record_user_start (user_id, start_time),
  KEY idx_record_plan (plan_id)
) ENGINE=InnoDB;

CREATE TABLE checkin (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  checkin_date DATE NOT NULL,
  checkin_time DATETIME NOT NULL,
  note VARCHAR(200) NULL,
  CONSTRAINT fk_checkin_user FOREIGN KEY (user_id) REFERENCES app_user(id),
  UNIQUE KEY uk_checkin_user_date (user_id, checkin_date),
  KEY idx_checkin_user_date (user_id, checkin_date)
) ENGINE=InnoDB;

CREATE TABLE wrong_question (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  subject VARCHAR(30) NOT NULL,
  question_text TEXT NULL,
  answer_text TEXT NULL,
  analysis_text TEXT NULL,
  image_path VARCHAR(255) NULL,
  difficulty VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
  mastery_status VARCHAR(20) NOT NULL DEFAULT 'UNREVIEWED',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_wrong_user FOREIGN KEY (user_id) REFERENCES app_user(id),
  CONSTRAINT ck_wrong_difficulty CHECK (difficulty IN ('EASY','MEDIUM','HARD')),
  CONSTRAINT ck_wrong_mastery CHECK (mastery_status IN ('UNREVIEWED','REVIEWING','MASTERED')),
  KEY idx_wrong_user_subject (user_id, subject),
  KEY idx_wrong_user_mastery (user_id, mastery_status)
) ENGINE=InnoDB;

CREATE TABLE resource_file (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(120) NOT NULL,
  description VARCHAR(500) NULL,
  original_name VARCHAR(255) NOT NULL,
  stored_name VARCHAR(80) NOT NULL,
  file_path VARCHAR(255) NOT NULL,
  file_size BIGINT NOT NULL,
  file_type VARCHAR(30) NOT NULL,
  upload_user_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  reject_reason VARCHAR(300) NULL,
  review_user_id BIGINT NULL,
  review_time DATETIME NULL,
  download_count INT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_resource_uploader FOREIGN KEY (upload_user_id) REFERENCES app_user(id),
  CONSTRAINT fk_resource_reviewer FOREIGN KEY (review_user_id) REFERENCES app_user(id),
  CONSTRAINT ck_resource_status CHECK (status IN ('PENDING','APPROVED','REJECTED','OFFLINE')),
  UNIQUE KEY uk_resource_stored_name (stored_name),
  KEY idx_resource_status_time (status, create_time),
  KEY idx_resource_uploader (upload_user_id, create_time)
) ENGINE=InnoDB;
