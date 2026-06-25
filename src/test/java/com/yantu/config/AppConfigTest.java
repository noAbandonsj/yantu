package com.yantu.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.ZoneId;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class AppConfigTest {

    @Test
    void readsTypedValuesFromProperties() {
        Properties properties = new Properties();
        properties.setProperty("db.url", "jdbc:mysql://localhost:3306/yantu_assistant");
        properties.setProperty("db.pool.maximumPoolSize", "10");
        properties.setProperty("upload.resource.maxBytes", "20971520");
        properties.setProperty("app.timezone", "Asia/Shanghai");

        AppConfig config = AppConfig.from(properties);

        assertEquals("jdbc:mysql://localhost:3306/yantu_assistant", config.getRequired("db.url"));
        assertEquals(10, config.getInt("db.pool.maximumPoolSize", 5));
        assertEquals(20971520L, config.getLong("upload.resource.maxBytes", 1024L));
        assertEquals(ZoneId.of("Asia/Shanghai"), config.getZoneId());
    }

    @Test
    void rejectsMissingRequiredValue() {
        AppConfig config = AppConfig.from(new Properties());

        assertThrows(IllegalStateException.class, () -> config.getRequired("db.url"));
    }
}
