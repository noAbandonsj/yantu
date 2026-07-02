CREATE DATABASE IF NOT EXISTS yantu_assistant_v2
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;
USE yantu_assistant_v2;

CREATE TABLE sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(30) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  nickname VARCHAR(50) NOT NULL,
  email VARCHAR(100) NULL,
  avatar VARCHAR(255) NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  last_login_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_sys_user_username (username),
  UNIQUE KEY uk_sys_user_email (email),
  CONSTRAINT ck_sys_user_role CHECK (role IN ('STUDENT','ADMIN')),
  CONSTRAINT ck_sys_user_status CHECK (status IN ('ACTIVE','DISABLED'))
) ENGINE=InnoDB;

CREATE TABLE system_setting (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  subjects_json JSON NOT NULL,
  default_subject VARCHAR(30) NULL,
  music_id VARCHAR(50) NOT NULL DEFAULT 'none',
  music_enabled TINYINT(1) NOT NULL DEFAULT 0,
  default_pomodoro_minutes INT NOT NULL DEFAULT 25,
  theme VARCHAR(30) NOT NULL DEFAULT 'ink',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_system_setting_user (user_id),
  CONSTRAINT fk_system_setting_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT ck_system_setting_pomodoro CHECK (default_pomodoro_minutes BETWEEN 1 AND 180),
  CONSTRAINT ck_system_setting_music CHECK (music_id IN ('none','piano_spirited_away')),
  CONSTRAINT ck_system_setting_theme CHECK (theme IN ('ink','night','grid','sakura'))
) ENGINE=InnoDB;

CREATE TABLE ai_config (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  enabled TINYINT(1) NOT NULL DEFAULT 0,
  provider VARCHAR(30) NOT NULL DEFAULT 'OPENAI_COMPATIBLE',
  base_url VARCHAR(255) NULL,
  api_key TEXT NULL,
  api_key_mask VARCHAR(80) NULL,
  text_model VARCHAR(100) NULL,
  vision_model VARCHAR(100) NULL,
  timeout_seconds INT NOT NULL DEFAULT 60,
  max_image_size_mb INT NOT NULL DEFAULT 5,
  updated_by BIGINT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_ai_config_updated_by FOREIGN KEY (updated_by) REFERENCES sys_user(id),
  CONSTRAINT ck_ai_config_provider CHECK (provider IN ('OPENAI_COMPATIBLE')),
  CONSTRAINT ck_ai_config_timeout CHECK (timeout_seconds BETWEEN 5 AND 180),
  CONSTRAINT ck_ai_config_image_size CHECK (max_image_size_mb BETWEEN 1 AND 20)
) ENGINE=InnoDB;

CREATE TABLE ai_conversation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_ai_conversation_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  KEY idx_ai_conversation_user_time (user_id, updated_at)
) ENGINE=InnoDB;

CREATE TABLE ai_message (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  conversation_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  role VARCHAR(20) NOT NULL,
  content TEXT NULL,
  attachment_type VARCHAR(30) NULL,
  attachment_path VARCHAR(255) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_ai_message_conversation FOREIGN KEY (conversation_id) REFERENCES ai_conversation(id) ON DELETE CASCADE,
  CONSTRAINT fk_ai_message_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT ck_ai_message_role CHECK (role IN ('USER','ASSISTANT','SYSTEM')),
  KEY idx_ai_message_conversation_time (conversation_id, created_at),
  KEY idx_ai_message_user_time (user_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE study_plan (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  subject VARCHAR(30) NOT NULL,
  daily_target_minutes INT NOT NULL,
  start_date DATE NOT NULL,
  target_date DATE NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_study_plan_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT ck_study_plan_minutes CHECK (daily_target_minutes BETWEEN 1 AND 1440),
  CONSTRAINT ck_study_plan_dates CHECK (start_date <= target_date),
  CONSTRAINT ck_study_plan_status CHECK (status IN ('ACTIVE','PAUSED','COMPLETED')),
  KEY idx_study_plan_user_status (user_id, status),
  KEY idx_study_plan_user_dates (user_id, start_date, target_date)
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
  paused_at DATETIME NULL,
  paused_seconds INT NOT NULL DEFAULT 0,
  study_date DATE NOT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_study_record_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT fk_study_record_plan FOREIGN KEY (plan_id) REFERENCES study_plan(id) ON DELETE SET NULL,
  CONSTRAINT ck_study_record_type CHECK (record_type IN ('POMODORO','MANUAL')),
  CONSTRAINT ck_study_record_status CHECK (status IN ('RUNNING','COMPLETED','CANCELLED')),
  CONSTRAINT ck_study_record_planned CHECK (planned_minutes IS NULL OR planned_minutes BETWEEN 1 AND 180),
  CONSTRAINT ck_study_record_duration CHECK (duration_minutes IS NULL OR duration_minutes BETWEEN 0 AND 720),
  KEY idx_study_record_user_status (user_id, status),
  KEY idx_study_record_user_date (user_id, study_date),
  KEY idx_study_record_plan (plan_id)
) ENGINE=InnoDB;

CREATE TABLE checkin (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  checkin_date DATE NOT NULL,
  study_minutes INT NOT NULL DEFAULT 0,
  remark VARCHAR(200) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_checkin_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  UNIQUE KEY uk_checkin_user_date (user_id, checkin_date),
  KEY idx_checkin_user_date (user_id, checkin_date)
) ENGINE=InnoDB;

CREATE TABLE wrong_question (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  subject VARCHAR(30) NOT NULL,
  title VARCHAR(120) NOT NULL,
  content TEXT NULL,
  answer TEXT NULL,
  analysis TEXT NULL,
  image_url VARCHAR(255) NULL,
  mastery_status VARCHAR(20) NOT NULL DEFAULT 'UNREVIEWED',
  difficulty VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_wrong_question_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT ck_wrong_question_mastery CHECK (mastery_status IN ('UNREVIEWED','REVIEWING','MASTERED')),
  CONSTRAINT ck_wrong_question_difficulty CHECK (difficulty IN ('EASY','MEDIUM','HARD')),
  KEY idx_wrong_question_user_subject (user_id, subject),
  KEY idx_wrong_question_user_mastery (user_id, mastery_status)
) ENGINE=InnoDB;

CREATE TABLE private_resource (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  category VARCHAR(50) NOT NULL,
  description VARCHAR(500) NULL,
  original_name VARCHAR(255) NOT NULL,
  storage_path VARCHAR(500) NOT NULL,
  file_size BIGINT NOT NULL,
  file_type VARCHAR(20) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_private_resource_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  KEY idx_private_resource_user_time (user_id, created_at)
) ENGINE=InnoDB;

CREATE TABLE resource (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(120) NOT NULL,
  category VARCHAR(50) NOT NULL,
  description VARCHAR(500) NULL,
  original_name VARCHAR(255) NOT NULL,
  storage_path VARCHAR(255) NOT NULL,
  file_size BIGINT NOT NULL,
  file_type VARCHAR(30) NOT NULL,
  uploader_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  reject_reason VARCHAR(300) NULL,
  reviewer_id BIGINT NULL,
  reviewed_at DATETIME NULL,
  source_private_resource_id BIGINT NULL,
  download_count INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_resource_uploader FOREIGN KEY (uploader_id) REFERENCES sys_user(id),
  CONSTRAINT fk_resource_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user(id),
  CONSTRAINT fk_resource_source_private FOREIGN KEY (source_private_resource_id) REFERENCES private_resource(id) ON DELETE SET NULL,
  CONSTRAINT ck_resource_status CHECK (status IN ('PENDING','APPROVED','REJECTED','OFFLINE')),
  KEY idx_resource_status_time (status, created_at),
  KEY idx_resource_uploader_time (uploader_id, created_at)
) ENGINE=InnoDB;
