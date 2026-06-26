package com.yantu.config;

import com.yantu.dao.UserDao;
import com.yantu.entity.User;
import com.yantu.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 应用启动时按环境变量 {@code YANTU_ADMIN_USERNAME} / {@code YANTU_ADMIN_PASSWORD}
 * 创建初始管理员。两个变量必须同时存在才生效；若该用户名已存在则跳过。
 * 日志只输出用户名，不输出明文密码。
 */
public final class InitialAdminBootstrap {

    public static final String ENV_USERNAME = "YANTU_ADMIN_USERNAME";
    public static final String ENV_PASSWORD = "YANTU_ADMIN_PASSWORD";

    private static final Logger log = LoggerFactory.getLogger(InitialAdminBootstrap.class);

    private InitialAdminBootstrap() {
    }

    public static void bootstrap(UserDao userDao, String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return;
        }
        String trimmedUsername = username.trim();
        if (userDao.findByUsername(trimmedUsername) != null) {
            log.info("Initial admin already exists, skip: {}", trimmedUsername);
            return;
        }
        User admin = new User();
        admin.setUsername(trimmedUsername);
        admin.setPasswordHash(PasswordUtil.hash(password));
        admin.setNickname(trimmedUsername);
        admin.setRole("ADMIN");
        admin.setStatus("ACTIVE");
        userDao.insert(admin);
        log.info("Initial admin created: {}", trimmedUsername);
    }
}
