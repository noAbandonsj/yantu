USE yantu_assistant_v2;

CREATE TABLE IF NOT EXISTS private_resource (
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

ALTER TABLE resource
  ADD COLUMN source_private_resource_id BIGINT NULL AFTER reviewed_at,
  ADD CONSTRAINT fk_resource_source_private
    FOREIGN KEY (source_private_resource_id) REFERENCES private_resource(id) ON DELETE SET NULL;
