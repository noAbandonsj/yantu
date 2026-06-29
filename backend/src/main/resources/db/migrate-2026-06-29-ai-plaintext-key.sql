USE yantu_assistant_v2;

-- AI 配置不再加密 API Key：将 api_key_cipher 列重命名为 api_key，明文存储。
-- 之前未配置加密主密钥时无法保存启用配置，历史 api_key_cipher 值不可解密，直接重命名即可。
DELIMITER $$

DROP PROCEDURE IF EXISTS migrate_yantu_ai_plaintext_key $$
CREATE PROCEDURE migrate_yantu_ai_plaintext_key()
BEGIN
  IF EXISTS (
    SELECT 1
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'ai_config'
      AND column_name = 'api_key_cipher'
  ) THEN
    ALTER TABLE ai_config CHANGE COLUMN api_key_cipher api_key TEXT NULL;
  END IF;
END $$

CALL migrate_yantu_ai_plaintext_key() $$
DROP PROCEDURE IF EXISTS migrate_yantu_ai_plaintext_key $$

DELIMITER ;
