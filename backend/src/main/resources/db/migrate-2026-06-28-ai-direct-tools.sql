USE yantu_assistant_v2;

CREATE TABLE IF NOT EXISTS ai_config (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  enabled TINYINT(1) NOT NULL DEFAULT 0,
  provider VARCHAR(30) NOT NULL DEFAULT 'OPENAI_COMPATIBLE',
  base_url VARCHAR(255) NULL,
  api_key_cipher TEXT NULL,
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

CREATE TABLE IF NOT EXISTS ai_conversation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_ai_conversation_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  KEY idx_ai_conversation_user_time (user_id, updated_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ai_message (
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

DELIMITER $$

DROP PROCEDURE IF EXISTS migrate_yantu_ai_direct_tools $$
CREATE PROCEDURE migrate_yantu_ai_direct_tools()
BEGIN
  IF EXISTS (
    SELECT 1
    FROM information_schema.table_constraints
    WHERE constraint_schema = DATABASE()
      AND table_name = 'system_setting'
      AND constraint_name = 'ck_system_setting_ai_wrong_mode'
  ) THEN
    ALTER TABLE system_setting DROP CHECK ck_system_setting_ai_wrong_mode;
  END IF;

  IF EXISTS (
    SELECT 1
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'system_setting'
      AND column_name = 'ai_wrong_question_save_mode'
  ) THEN
    ALTER TABLE system_setting DROP COLUMN ai_wrong_question_save_mode;
  END IF;

  IF EXISTS (
    SELECT 1
    FROM information_schema.table_constraints
    WHERE constraint_schema = DATABASE()
      AND table_name = 'ai_message'
      AND constraint_name = 'ck_ai_message_structured_type'
  ) THEN
    ALTER TABLE ai_message DROP CHECK ck_ai_message_structured_type;
  END IF;

  IF EXISTS (
    SELECT 1
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'ai_message'
      AND column_name = 'structured_payload'
  ) THEN
    ALTER TABLE ai_message DROP COLUMN structured_payload;
  END IF;

  IF EXISTS (
    SELECT 1
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'ai_message'
      AND column_name = 'structured_type'
  ) THEN
    ALTER TABLE ai_message DROP COLUMN structured_type;
  END IF;
END $$

CALL migrate_yantu_ai_direct_tools() $$
DROP PROCEDURE IF EXISTS migrate_yantu_ai_direct_tools $$

DELIMITER ;
