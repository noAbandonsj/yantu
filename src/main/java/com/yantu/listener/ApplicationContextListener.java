package com.yantu.listener;

import com.yantu.config.AppConfig;
import com.yantu.config.InitialAdminBootstrap;
import com.yantu.dao.impl.UserDaoImpl;
import com.yantu.util.DbUtil;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ApplicationContextListener implements ServletContextListener {
    public static final String APP_CONFIG_ATTRIBUTE = "APP_CONFIG";

    private static final Logger log = LoggerFactory.getLogger(ApplicationContextListener.class);

    @Override
    public void contextInitialized(ServletContextEvent event) {
        AppConfig appConfig = AppConfig.load();
        HikariDataSource dataSource = createDataSource(appConfig);
        validateConnection(dataSource);
        validateUploadRoot(appConfig);

        DbUtil.initialize(dataSource);
        ServletContext servletContext = event.getServletContext();
        servletContext.setAttribute(APP_CONFIG_ATTRIBUTE, appConfig);
        InitialAdminBootstrap.bootstrap(new UserDaoImpl(),
                System.getenv(InitialAdminBootstrap.ENV_USERNAME),
                System.getenv(InitialAdminBootstrap.ENV_PASSWORD));
        log.info("Yantu application initialized");
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        DbUtil.shutdown();
        log.info("Yantu application stopped");
    }

    private HikariDataSource createDataSource(AppConfig appConfig) {
        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setDriverClassName("com.mysql.cj.jdbc.Driver");
        hikariConfig.setJdbcUrl(appConfig.getRequired("db.url"));
        hikariConfig.setUsername(appConfig.getRequired("db.username"));
        hikariConfig.setPassword(appConfig.getRequired("db.password"));
        hikariConfig.setMaximumPoolSize(appConfig.getInt("db.pool.maximumPoolSize", 10));
        hikariConfig.setPoolName("YantuHikariPool");
        return new HikariDataSource(hikariConfig);
    }

    private void validateConnection(HikariDataSource dataSource) {
        try (Connection ignored = dataSource.getConnection()) {
            log.info("Database connection validated");
        } catch (SQLException e) {
            dataSource.close();
            throw new IllegalStateException("Database connection validation failed", e);
        }
    }

    private void validateUploadRoot(AppConfig appConfig) {
        Path uploadRoot = Path.of(appConfig.getRequired("upload.root")).toAbsolutePath().normalize();
        try {
            Files.createDirectories(uploadRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to create upload root: " + uploadRoot, e);
        }
        if (!Files.isDirectory(uploadRoot) || !Files.isWritable(uploadRoot)) {
            throw new IllegalStateException("Upload root is not writable: " + uploadRoot);
        }
    }
}
