package com.yantu.db;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaScriptTest {
    @Test
    void schemaContainsRequiredTables() throws Exception {
        String sql = Files.readString(Path.of("src/main/resources/db/schema.sql"));

        assertThat(sql).contains("CREATE TABLE sys_user");
        assertThat(sql).contains("CREATE TABLE ai_config");
        assertThat(sql).contains("CREATE TABLE ai_conversation");
        assertThat(sql).contains("CREATE TABLE ai_message");
        assertThat(sql).contains("CREATE TABLE study_plan");
        assertThat(sql).contains("CREATE TABLE study_record");
        assertThat(sql).contains("CREATE TABLE checkin");
        assertThat(sql).contains("CREATE TABLE wrong_question");
        assertThat(sql).contains("CREATE TABLE resource");
        assertThat(sql).contains("CREATE TABLE private_resource");
        assertThat(sql).contains("source_private_resource_id BIGINT NULL");
        assertThat(sql).contains("CONSTRAINT fk_private_resource_user FOREIGN KEY (user_id) REFERENCES sys_user(id)");
        assertThat(sql).contains("CREATE TABLE system_setting");
        assertThat(sql).contains("UNIQUE KEY uk_system_setting_user");
    }

    @Test
    void schemaDoesNotContainRemovedAiDraftColumns() throws Exception {
        String sql = Files.readString(Path.of("src/main/resources/db/schema.sql"));

        assertThat(sql).doesNotContain("ai_wrong_question_save_mode");
        assertThat(sql).doesNotContain("structured_type");
        assertThat(sql).doesNotContain("structured_payload");
    }

    @Test
    void schemaStoresAiApiKeyInPlaintextColumn() throws Exception {
        String schema = Files.readString(Path.of("src/main/resources/db/schema.sql"));
        String migration = Files.readString(Path.of("src/main/resources/db/migrate-2026-06-29-ai-plaintext-key.sql"));

        assertThat(schema).contains("api_key TEXT NULL");
        assertThat(schema).doesNotContain("api_key_cipher");
        assertThat(migration).contains("CHANGE COLUMN api_key_cipher api_key");
    }

    @Test
    void aiDirectToolMigrationCreatesAiTablesAndDropsDraftColumns() throws Exception {
        String sql = Files.readString(Path.of("src/main/resources/db/migrate-2026-06-28-ai-direct-tools.sql"));

        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS ai_config");
        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS ai_conversation");
        assertThat(sql).contains("CREATE TABLE IF NOT EXISTS ai_message");
        assertThat(sql).contains("DROP CHECK ck_system_setting_ai_wrong_mode");
        assertThat(sql).contains("DROP COLUMN ai_wrong_question_save_mode");
        assertThat(sql).contains("DROP CHECK ck_ai_message_structured_type");
        assertThat(sql).contains("DROP COLUMN structured_payload");
        assertThat(sql).contains("DROP COLUMN structured_type");
    }
}
