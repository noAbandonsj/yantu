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
        assertThat(sql).contains("CREATE TABLE study_plan");
        assertThat(sql).contains("CREATE TABLE study_record");
        assertThat(sql).contains("CREATE TABLE checkin");
        assertThat(sql).contains("CREATE TABLE wrong_question");
        assertThat(sql).contains("CREATE TABLE resource");
        assertThat(sql).contains("CREATE TABLE system_setting");
        assertThat(sql).contains("UNIQUE KEY uk_system_setting_user");
    }
}
