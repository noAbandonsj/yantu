# Spring Boot Vue 3 Migration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebuild 研途助手 as a Spring Boot 3 backend and Vue 3 frontend, with new database tables and no legacy data migration.

**Architecture:** Keep the legacy JSP/Servlet `src/` tree untouched while building `backend/` and `frontend/` side by side. Implement backend API contracts first, then connect Vue pages to real APIs. Commit after each task so the migration remains reviewable and revertable.

**Tech Stack:** JDK 17, Spring Boot 3.x, Spring Security, JWT, MyBatis-Plus, MySQL 8.x, Maven, Vue 3, Vite, TypeScript, Pinia, Vue Router, Axios, Element Plus, ECharts.

---

## Scope Notes

This is a full architecture migration. The implementation should remain incremental:

- This execution pass is backend-only. Implement Tasks 1-9 plus backend documentation and backend verification only.
- The user explicitly approved working directly on the `master` branch for this backend pass.
- Do not modify legacy `src/` or root `pom.xml` until the new version is accepted.
- Do not migrate old data.
- Create new tables named `sys_user`, `study_plan`, `checkin`, `study_record`, `wrong_question`, and `resource`.
- Preserve first-phase feature coverage: auth, user profile, plans, checkins, timer, wrong questions, resources, statistics, and admin pages.
- Keep extra features out of scope: refresh tokens, messages, cloud storage, complex RBAC, realtime collaboration.
- Frontend Tasks 10-13 remain planned for a later pass and must not be implemented in this backend-only pass.

## File Structure Map

Create these top-level areas:

```text
E:\jsp
├─ backend/
│  ├─ pom.xml
│  ├─ src/main/java/com/yantu/
│  │  ├─ YantuApplication.java
│  │  ├─ common/
│  │  ├─ config/
│  │  ├─ security/
│  │  ├─ user/
│  │  ├─ plan/
│  │  ├─ study/
│  │  ├─ wrong/
│  │  ├─ resource/
│  │  ├─ statistics/
│  │  └─ admin/
│  ├─ src/main/resources/
│  │  ├─ application.yml
│  │  └─ db/schema.sql
│  └─ src/test/java/com/yantu/
├─ frontend/
│  ├─ package.json
│  ├─ vite.config.ts
│  ├─ index.html
│  └─ src/
│     ├─ api/
│     ├─ layouts/
│     ├─ router/
│     ├─ stores/
│     ├─ utils/
│     └─ views/
└─ docs/
```

Back-end module convention:

```text
backend/src/main/java/com/yantu/<module>/
├─ controller/
├─ service/
├─ mapper/
├─ entity/
├─ dto/
└─ vo/
```

---

### Task 1: Backend Foundation

**Files:**
- Create: `backend/pom.xml`
- Create: `backend/src/main/java/com/yantu/YantuApplication.java`
- Create: `backend/src/main/java/com/yantu/common/api/ApiResponse.java`
- Create: `backend/src/main/java/com/yantu/common/api/PageResponse.java`
- Create: `backend/src/main/java/com/yantu/common/exception/BusinessException.java`
- Create: `backend/src/main/java/com/yantu/common/exception/GlobalExceptionHandler.java`
- Create: `backend/src/main/resources/application.yml`
- Test: `backend/src/test/java/com/yantu/common/api/ApiResponseTest.java`

- [ ] **Step 1: Create the backend Maven project**

Create `backend/pom.xml` with Spring Boot, validation, security, MyBatis-Plus, MySQL, JWT, Lombok, and test dependencies:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.2</version>
        <relativePath/>
    </parent>
    <groupId>com.yantu</groupId>
    <artifactId>yantu-backend</artifactId>
    <version>2.0.0</version>
    <properties>
        <java.version>17</java.version>
        <mybatis-plus.version>3.5.7</mybatis-plus.version>
        <jjwt.version>0.12.6</jjwt.version>
    </properties>
    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>com.baomidou</groupId>
            <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
            <version>${mybatis-plus.version}</version>
        </dependency>
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-api</artifactId>
            <version>${jjwt.version}</version>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-impl</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-jackson</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Add the Spring Boot entrypoint**

Create `backend/src/main/java/com/yantu/YantuApplication.java`:

```java
package com.yantu;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.yantu.**.mapper")
public class YantuApplication {
    public static void main(String[] args) {
        SpringApplication.run(YantuApplication.class, args);
    }
}
```

- [ ] **Step 3: Add common response objects**

Create `ApiResponse.java` and `PageResponse.java`:

```java
package com.yantu.common.api;

public record ApiResponse<T>(int code, String message, T data, String traceId) {
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(200, "success", data, null);
    }

    public static <T> ApiResponse<T> failure(int code, String message, String traceId) {
        return new ApiResponse<>(code, message, null, traceId);
    }
}
```

```java
package com.yantu.common.api;

import java.util.List;

public record PageResponse<T>(List<T> records, long page, long size, long total) {
    public long totalPages() {
        return size <= 0 ? 0 : (total + size - 1) / size;
    }
}
```

- [ ] **Step 4: Add exception handling**

Create `BusinessException.java` and `GlobalExceptionHandler.java`:

```java
package com.yantu.common.exception;

import org.springframework.http.HttpStatus;

public class BusinessException extends RuntimeException {
    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
```

```java
package com.yantu.common.exception;

import com.yantu.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException ex) {
        return ResponseEntity.status(ex.status())
                .body(ApiResponse.failure(ex.status().value(), ex.getMessage(), null));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class})
    public ResponseEntity<ApiResponse<Void>> handleValidation(Exception ex) {
        return ResponseEntity.badRequest().body(ApiResponse.failure(400, "参数错误", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleSystem(Exception ex, HttpServletRequest request) {
        String traceId = UUID.randomUUID().toString();
        request.setAttribute("traceId", traceId);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.failure(500, "系统异常", traceId));
    }
}
```

- [ ] **Step 5: Add baseline configuration**

Create `backend/src/main/resources/application.yml`:

```yaml
server:
  port: 8081

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/yantu_assistant_v2?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai
    username: yantu
    password: change-me
    driver-class-name: com.mysql.cj.jdbc.Driver
  jackson:
    time-zone: Asia/Shanghai
    default-property-inclusion: non_null
  servlet:
    multipart:
      max-file-size: 20MB
      max-request-size: 25MB

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
  global-config:
    db-config:
      id-type: auto

yantu:
  jwt:
    secret: "yantu-dev-jwt-secret-20260626-32bytes"
    expires-minutes: 120
  upload:
    root: D:/yantu-uploads-v2
    image-max-bytes: 5242880
    resource-max-bytes: 20971520
```

- [ ] **Step 6: Add and run the foundation test**

Create `backend/src/test/java/com/yantu/common/api/ApiResponseTest.java`:

```java
package com.yantu.common.api;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApiResponseTest {
    @Test
    void successUsesStandardShape() {
        ApiResponse<String> response = ApiResponse.success("ok");

        assertThat(response.code()).isEqualTo(200);
        assertThat(response.message()).isEqualTo("success");
        assertThat(response.data()).isEqualTo("ok");
        assertThat(response.traceId()).isNull();
    }
}
```

Run:

```powershell
cd E:\jsp\backend
mvn test
```

Expected: build succeeds and `ApiResponseTest` passes.

- [ ] **Step 7: Commit backend foundation**

```powershell
cd E:\jsp
git add backend
git commit -m "feat: create spring boot backend foundation"
```

---

### Task 2: Database Schema

**Files:**
- Create: `backend/src/main/resources/db/schema.sql`
- Create: `backend/src/main/resources/db/seed-dev.sql`
- Test: `backend/src/test/java/com/yantu/db/SchemaScriptTest.java`

- [ ] **Step 1: Create the new schema script**

Create `backend/src/main/resources/db/schema.sql` with these tables:

```sql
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
  download_count INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_resource_uploader FOREIGN KEY (uploader_id) REFERENCES sys_user(id),
  CONSTRAINT fk_resource_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user(id),
  CONSTRAINT ck_resource_status CHECK (status IN ('PENDING','APPROVED','REJECTED','OFFLINE')),
  KEY idx_resource_status_time (status, created_at),
  KEY idx_resource_uploader_time (uploader_id, created_at)
) ENGINE=InnoDB;
```

- [ ] **Step 2: Create development seed data**

Create `backend/src/main/resources/db/seed-dev.sql` with one admin and one student. Use BCrypt hashes generated by the app or a trusted tool before committing real seed passwords.

```sql
USE yantu_assistant_v2;

INSERT INTO sys_user(username, password_hash, nickname, email, role, status)
VALUES
  ('admin', '$2a$12$5zpc5o9BB1GbCW3fUcIBVOPcBDudWFNVPtBdJmiXMrESWj77gS54G', '管理员', 'admin@example.com', 'ADMIN', 'ACTIVE'),
  ('student', '$2a$12$jchE/fRoGCErTIpWRtCW4u7nEmekXLhcymBhGB1eu0c6GXiaQr24O', '学生', 'student@example.com', 'STUDENT', 'ACTIVE');
```

- [ ] **Step 3: Add schema smoke test**

Create `backend/src/test/java/com/yantu/db/SchemaScriptTest.java`:

```java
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
    }
}
```

- [ ] **Step 4: Run backend tests**

```powershell
cd E:\jsp\backend
mvn test
```

Expected: `SchemaScriptTest` and previous tests pass.

- [ ] **Step 5: Commit schema**

```powershell
cd E:\jsp
git add backend/src/main/resources/db backend/src/test/java/com/yantu/db
git commit -m "feat: add spring boot database schema"
```

---

### Task 3: Security and Auth

**Files:**
- Create: `backend/src/main/java/com/yantu/security/JwtProperties.java`
- Create: `backend/src/main/java/com/yantu/security/JwtService.java`
- Create: `backend/src/main/java/com/yantu/security/LoginUser.java`
- Create: `backend/src/main/java/com/yantu/security/JwtAuthenticationFilter.java`
- Create: `backend/src/main/java/com/yantu/config/SecurityConfig.java`
- Create: `backend/src/main/java/com/yantu/user/entity/SysUser.java`
- Create: `backend/src/main/java/com/yantu/user/mapper/SysUserMapper.java`
- Create: `backend/src/main/java/com/yantu/user/dto/RegisterRequest.java`
- Create: `backend/src/main/java/com/yantu/user/dto/LoginRequest.java`
- Create: `backend/src/main/java/com/yantu/user/vo/LoginResponse.java`
- Create: `backend/src/main/java/com/yantu/user/service/AuthService.java`
- Create: `backend/src/main/java/com/yantu/user/controller/AuthController.java`
- Test: `backend/src/test/java/com/yantu/security/JwtServiceTest.java`
- Test: `backend/src/test/java/com/yantu/user/service/AuthServiceTest.java`

- [ ] **Step 1: Write JWT service test**

Create `JwtServiceTest.java`:

```java
package com.yantu.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    @Test
    void createsAndParsesToken() {
        JwtProperties properties = new JwtProperties(
                "01234567890123456789012345678901",
                120
        );
        JwtService service = new JwtService(properties);

        String token = service.createToken(7L, "alice", "STUDENT");

        LoginUser user = service.parse(token);
        assertThat(user.id()).isEqualTo(7L);
        assertThat(user.username()).isEqualTo("alice");
        assertThat(user.role()).isEqualTo("STUDENT");
    }
}
```

- [ ] **Step 2: Implement JWT objects**

Create:

```java
package com.yantu.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "yantu.jwt")
public record JwtProperties(String secret, long expiresMinutes) {
}
```

```java
package com.yantu.security;

public record LoginUser(Long id, String username, String nickname, String role) {
}
```

```java
package com.yantu.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

public class JwtService {
    private final JwtProperties properties;
    private final SecretKey key;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String createToken(Long userId, String username, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(username)
                .claim("uid", userId)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(properties.expiresMinutes() * 60)))
                .signWith(key)
                .compact();
    }

    public LoginUser parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token)
                .getPayload();
        Long userId = claims.get("uid", Number.class).longValue();
        String role = claims.get("role", String.class);
        return new LoginUser(userId, claims.getSubject(), null, role);
    }
}
```

- [ ] **Step 3: Add security configuration**

Create `SecurityConfig.java`:

```java
package com.yantu.config;

import com.yantu.security.JwtAuthenticationFilter;
import com.yantu.security.JwtProperties;
import com.yantu.security.JwtService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {
    @Bean
    JwtService jwtService(JwtProperties properties) {
        return new JwtService(properties);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
```

Create `JwtAuthenticationFilter.java`:

```java
package com.yantu.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            LoginUser user = jwtService.parse(header.substring(7));
            var auth = new UsernamePasswordAuthenticationToken(
                    user,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.role()))
            );
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        chain.doFilter(request, response);
    }
}
```

- [ ] **Step 4: Implement auth API**

Create `SysUser`, mapper, DTOs, VO, service, and controller:

```java
package com.yantu.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {
    private Long id;
    private String username;
    private String passwordHash;
    private String nickname;
    private String email;
    private String avatar;
    private String role;
    private String status;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

```java
package com.yantu.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yantu.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
```

```java
package com.yantu.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_]{4,30}$") String username,
        @NotBlank @Size(min = 8, max = 30) String password,
        @NotBlank @Size(min = 1, max = 50) String nickname,
        @Email String email
) {
}
```

```java
package com.yantu.user.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String username, @NotBlank String password) {
}
```

```java
package com.yantu.user.vo;

public record LoginResponse(String accessToken, Long userId, String username, String nickname, String role) {
}
```

```java
package com.yantu.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.security.JwtService;
import com.yantu.user.dto.LoginRequest;
import com.yantu.user.dto.RegisterRequest;
import com.yantu.user.entity.SysUser;
import com.yantu.user.mapper.SysUserMapper;
import com.yantu.user.vo.LoginResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(SysUserMapper userMapper, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public void register(RegisterRequest request) {
        boolean exists = userMapper.exists(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.username()));
        if (exists) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(request.username());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname());
        user.setEmail(request.email());
        user.setRole("STUDENT");
        user.setStatus("ACTIVE");
        userMapper.insert(user);
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.username()));
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "账号已禁用");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);
        String token = jwtService.createToken(user.getId(), user.getUsername(), user.getRole());
        return new LoginResponse(token, user.getId(), user.getUsername(), user.getNickname(), user.getRole());
    }
}
```

```java
package com.yantu.user.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.user.dto.LoginRequest;
import com.yantu.user.dto.RegisterRequest;
import com.yantu.user.service.AuthService;
import com.yantu.user.vo.LoginResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ApiResponse.success(null);
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }
}
```

- [ ] **Step 5: Run targeted tests**

```powershell
cd E:\jsp\backend
mvn test -Dtest=JwtServiceTest
```

Expected: JWT test passes.

- [ ] **Step 6: Commit auth**

```powershell
cd E:\jsp
git add backend
git commit -m "feat: add jwt auth backend"
```

---

### Task 4: User Profile and Admin Users

**Files:**
- Create: `backend/src/main/java/com/yantu/user/dto/UpdateProfileRequest.java`
- Create: `backend/src/main/java/com/yantu/user/dto/ChangePasswordRequest.java`
- Create: `backend/src/main/java/com/yantu/user/dto/AdminUserStatusRequest.java`
- Create: `backend/src/main/java/com/yantu/user/vo/UserProfileResponse.java`
- Create: `backend/src/main/java/com/yantu/user/controller/UserController.java`
- Create: `backend/src/main/java/com/yantu/admin/controller/AdminUserController.java`
- Modify: `backend/src/main/java/com/yantu/user/service/UserService.java`
- Test: `backend/src/test/java/com/yantu/user/service/UserServiceTest.java`

- [ ] **Step 1: Add profile DTOs**

```java
package com.yantu.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Size(max = 50) String nickname,
        @Email String email
) {
}
```

```java
package com.yantu.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank String oldPassword,
        @NotBlank @Size(min = 8, max = 30) String newPassword
) {
}
```

```java
package com.yantu.user.dto;

import jakarta.validation.constraints.Pattern;

public record AdminUserStatusRequest(@Pattern(regexp = "ACTIVE|DISABLED") String status) {
}
```

```java
package com.yantu.user.vo;

public record UserProfileResponse(Long id, String username, String nickname, String email, String avatar, String role, String status) {
}
```

- [ ] **Step 2: Implement current-user service methods**

Create or extend `UserService` with these method signatures and behavior:

```java
public UserProfileResponse getProfile(Long userId);
public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request);
public void changePassword(Long userId, ChangePasswordRequest request);
public void updateUserStatus(Long adminUserId, Long targetUserId, AdminUserStatusRequest request);
```

Rules:

- `getProfile` returns only the current user's public profile fields.
- `updateProfile` checks email uniqueness when email is not blank.
- `changePassword` verifies old password before saving a BCrypt hash.
- `updateUserStatus` rejects `adminUserId.equals(targetUserId)` with HTTP 409.

- [ ] **Step 3: Add user and admin controllers**

Create `UserController`:

```java
package com.yantu.user.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.security.LoginUser;
import com.yantu.user.dto.ChangePasswordRequest;
import com.yantu.user.dto.UpdateProfileRequest;
import com.yantu.user.service.UserService;
import com.yantu.user.vo.UserProfileResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> me(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(userService.getProfile(user.id()));
    }

    @PutMapping("/me")
    public ApiResponse<UserProfileResponse> update(@AuthenticationPrincipal LoginUser user,
                                                   @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.success(userService.updateProfile(user.id(), request));
    }

    @PutMapping("/password")
    public ApiResponse<Void> password(@AuthenticationPrincipal LoginUser user,
                                      @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(user.id(), request);
        return ApiResponse.success(null);
    }
}
```

Create `AdminUserController`:

```java
package com.yantu.admin.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.security.LoginUser;
import com.yantu.user.dto.AdminUserStatusRequest;
import com.yantu.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<Void> status(@AuthenticationPrincipal LoginUser admin,
                                    @PathVariable Long id,
                                    @Valid @RequestBody AdminUserStatusRequest request) {
        userService.updateUserStatus(admin.id(), id, request);
        return ApiResponse.success(null);
    }
}
```

- [ ] **Step 4: Add service tests**

Create tests for:

```java
@Test
void adminCannotDisableSelf() {
    assertThatThrownBy(() -> userService.updateUserStatus(1L, 1L, new AdminUserStatusRequest("DISABLED")))
            .isInstanceOf(BusinessException.class)
            .hasMessage("管理员不能禁用自己的账号");
}

@Test
void changePasswordRejectsWrongOldPassword() {
    assertThatThrownBy(() -> userService.changePassword(1L, new ChangePasswordRequest("bad", "Newpass123")))
            .isInstanceOf(BusinessException.class)
            .hasMessage("原密码错误");
}
```

- [ ] **Step 5: Run tests and commit**

```powershell
cd E:\jsp\backend
mvn test -Dtest=UserServiceTest
cd E:\jsp
git add backend
git commit -m "feat: add user profile and admin status APIs"
```

---

### Task 5: Study Plans

**Files:**
- Create: `backend/src/main/java/com/yantu/plan/entity/StudyPlan.java`
- Create: `backend/src/main/java/com/yantu/plan/mapper/StudyPlanMapper.java`
- Create: `backend/src/main/java/com/yantu/plan/dto/PlanRequest.java`
- Create: `backend/src/main/java/com/yantu/plan/dto/PlanStatusRequest.java`
- Create: `backend/src/main/java/com/yantu/plan/vo/PlanResponse.java`
- Create: `backend/src/main/java/com/yantu/plan/service/PlanService.java`
- Create: `backend/src/main/java/com/yantu/plan/controller/PlanController.java`
- Test: `backend/src/test/java/com/yantu/plan/service/PlanServiceTest.java`

- [ ] **Step 1: Write plan service tests**

Add tests for date validation, minute range, owner isolation, and completed-plan status:

```java
@Test
void rejectsStartDateAfterTargetDate() {
    PlanRequest request = new PlanRequest("数学强化", "数学", 60,
            LocalDate.of(2026, 9, 1), LocalDate.of(2026, 8, 1), "备注");

    assertThatThrownBy(() -> planService.create(1L, request))
            .isInstanceOf(BusinessException.class)
            .hasMessage("开始日期不能晚于目标日期");
}

@Test
void updateRequiresOwner() {
    assertThatThrownBy(() -> planService.update(1L, 99L, validRequest()))
            .isInstanceOf(BusinessException.class)
            .hasMessage("计划不存在");
}
```

- [ ] **Step 2: Implement entity and DTOs**

Use fields matching `study_plan`:

```java
@Data
@TableName("study_plan")
public class StudyPlan {
    private Long id;
    private Long userId;
    private String title;
    private String subject;
    private Integer dailyTargetMinutes;
    private LocalDate startDate;
    private LocalDate targetDate;
    private String status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

```java
public record PlanRequest(
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 30) String subject,
        @Min(1) @Max(1440) Integer dailyTargetMinutes,
        @NotNull LocalDate startDate,
        @NotNull LocalDate targetDate,
        @Size(max = 500) String remark
) {
}
```

```java
public record PlanStatusRequest(@Pattern(regexp = "ACTIVE|PAUSED|COMPLETED") String status) {
}
```

- [ ] **Step 3: Implement service**

Service methods:

```java
public PageResponse<PlanResponse> list(Long userId, int page, int size, String status, String subject);
public PlanResponse create(Long userId, PlanRequest request);
public PlanResponse update(Long userId, Long planId, PlanRequest request);
public void delete(Long userId, Long planId);
public PlanResponse updateStatus(Long userId, Long planId, PlanStatusRequest request);
```

Required query pattern for owner isolation:

```java
new LambdaQueryWrapper<StudyPlan>()
    .eq(StudyPlan::getId, planId)
    .eq(StudyPlan::getUserId, userId)
```

- [ ] **Step 4: Add controller**

Expose:

```java
GET    /api/plans
POST   /api/plans
PUT    /api/plans/{id}
DELETE /api/plans/{id}
PATCH  /api/plans/{id}/status
```

Every method uses `@AuthenticationPrincipal LoginUser user`.

- [ ] **Step 5: Run tests and commit**

```powershell
cd E:\jsp\backend
mvn test -Dtest=PlanServiceTest
cd E:\jsp
git add backend
git commit -m "feat: add study plan APIs"
```

---

### Task 6: Study Records, Timer, and Checkins

**Files:**
- Create: `backend/src/main/java/com/yantu/study/entity/StudyRecord.java`
- Create: `backend/src/main/java/com/yantu/study/entity/Checkin.java`
- Create: `backend/src/main/java/com/yantu/study/mapper/StudyRecordMapper.java`
- Create: `backend/src/main/java/com/yantu/study/mapper/CheckinMapper.java`
- Create: `backend/src/main/java/com/yantu/study/dto/TimerStartRequest.java`
- Create: `backend/src/main/java/com/yantu/study/dto/TimerRecordRequest.java`
- Create: `backend/src/main/java/com/yantu/study/dto/ManualRecordRequest.java`
- Create: `backend/src/main/java/com/yantu/study/dto/CheckinRequest.java`
- Create: `backend/src/main/java/com/yantu/study/vo/StudyRecordResponse.java`
- Create: `backend/src/main/java/com/yantu/study/service/StudyService.java`
- Create: `backend/src/main/java/com/yantu/study/controller/StudyController.java`
- Test: `backend/src/test/java/com/yantu/study/service/StudyServiceTest.java`

- [ ] **Step 1: Write timer and checkin tests**

Include these cases:

```java
@Test
void oneUserCanOnlyHaveOneRunningTimer() {
    studyService.startTimer(1L, new TimerStartRequest(null, "英语", 25));

    assertThatThrownBy(() -> studyService.startTimer(1L, new TimerStartRequest(null, "英语", 25)))
            .isInstanceOf(BusinessException.class)
            .hasMessage("已有运行中的番茄钟");
}

@Test
void duplicateCheckinReturnsConflict() {
    studyService.checkin(1L, new CheckinRequest("今天完成复习"));

    assertThatThrownBy(() -> studyService.checkin(1L, new CheckinRequest("再次打卡")))
            .isInstanceOf(BusinessException.class)
            .hasMessage("今天已经打卡");
}
```

- [ ] **Step 2: Implement request records**

```java
public record TimerStartRequest(Long planId, @NotBlank String subject, @Min(1) @Max(180) Integer plannedMinutes) {
}

public record TimerRecordRequest(@NotNull Long recordId) {
}

public record ManualRecordRequest(Long planId, @NotBlank String subject, @NotNull LocalDate studyDate,
                                  @Min(1) @Max(720) Integer durationMinutes, @Size(max = 500) String remark) {
}

public record CheckinRequest(@Size(max = 200) String remark) {
}
```

- [ ] **Step 3: Implement timer rules**

`StudyService` methods:

```java
public StudyRecordResponse running(Long userId);
@Transactional public StudyRecordResponse startTimer(Long userId, TimerStartRequest request);
@Transactional public StudyRecordResponse completeTimer(Long userId, TimerRecordRequest request);
@Transactional public StudyRecordResponse cancelTimer(Long userId, TimerRecordRequest request);
@Transactional public StudyRecordResponse manual(Long userId, ManualRecordRequest request);
@Transactional public void checkin(Long userId, CheckinRequest request);
```

Rules:

- `startTimer` rejects existing `RUNNING` record for the same user.
- `completeTimer` selects by `recordId + userId + RUNNING`.
- Completion before planned minutes have elapsed returns HTTP 409.
- `cancelTimer` sets `status=CANCELLED` and `durationMinutes=0`.
- `manual` rejects dates after today.
- `checkin` uses server date and `checkin(user_id, checkin_date)` uniqueness.

- [ ] **Step 4: Expose study endpoints**

```text
GET  /api/study-records/running
POST /api/study-records/timer/start
POST /api/study-records/timer/complete
POST /api/study-records/timer/cancel
POST /api/study-records/manual
POST /api/checkins
GET  /api/checkins/recent
```

- [ ] **Step 5: Run tests and commit**

```powershell
cd E:\jsp\backend
mvn test -Dtest=StudyServiceTest
cd E:\jsp
git add backend
git commit -m "feat: add study records timer and checkins"
```

---

### Task 7: Wrong Questions

**Files:**
- Create: `backend/src/main/java/com/yantu/wrong/entity/WrongQuestion.java`
- Create: `backend/src/main/java/com/yantu/wrong/mapper/WrongQuestionMapper.java`
- Create: `backend/src/main/java/com/yantu/wrong/dto/WrongQuestionRequest.java`
- Create: `backend/src/main/java/com/yantu/wrong/dto/MasteryRequest.java`
- Create: `backend/src/main/java/com/yantu/wrong/vo/WrongQuestionResponse.java`
- Create: `backend/src/main/java/com/yantu/wrong/service/WrongQuestionService.java`
- Create: `backend/src/main/java/com/yantu/wrong/controller/WrongQuestionController.java`
- Test: `backend/src/test/java/com/yantu/wrong/service/WrongQuestionServiceTest.java`

- [ ] **Step 1: Write wrong-question tests**

```java
@Test
void contentOrImageIsRequired() {
    WrongQuestionRequest request = new WrongQuestionRequest("数学", "标题", null, null, null, null, "MEDIUM");

    assertThatThrownBy(() -> wrongQuestionService.create(1L, request, null))
            .isInstanceOf(BusinessException.class)
            .hasMessage("题目内容和图片不能同时为空");
}

@Test
void updateRequiresOwner() {
    assertThatThrownBy(() -> wrongQuestionService.update(2L, 1L, validRequest(), null))
            .isInstanceOf(BusinessException.class)
            .hasMessage("错题不存在");
}
```

- [ ] **Step 2: Implement DTOs and service signatures**

```java
public record WrongQuestionRequest(
        @NotBlank String subject,
        @NotBlank String title,
        String content,
        String answer,
        String analysis,
        String imageUrl,
        @Pattern(regexp = "EASY|MEDIUM|HARD") String difficulty
) {
}

public record MasteryRequest(@Pattern(regexp = "UNREVIEWED|REVIEWING|MASTERED") String masteryStatus) {
}
```

Service methods:

```java
public PageResponse<WrongQuestionResponse> list(Long userId, int page, int size, String subject, String masteryStatus, String keyword);
public WrongQuestionResponse create(Long userId, WrongQuestionRequest request, MultipartFile image);
public WrongQuestionResponse update(Long userId, Long id, WrongQuestionRequest request, MultipartFile image);
public void delete(Long userId, Long id);
public WrongQuestionResponse updateMastery(Long userId, Long id, MasteryRequest request);
```

- [ ] **Step 3: Implement file handling**

Use this path policy:

```java
Path root = uploadRoot.resolve("wrong-images").resolve(YearMonth.now().toString().replace("-", "/"));
String storedName = UUID.randomUUID() + "." + extension;
Path target = root.resolve(storedName).normalize();
if (!target.startsWith(uploadRoot.normalize())) {
    throw new BusinessException(HttpStatus.BAD_REQUEST, "文件路径非法");
}
```

Allowed extensions: `jpg`, `jpeg`, `png`, `webp`.

- [ ] **Step 4: Expose endpoints**

```text
GET    /api/wrong-questions
POST   /api/wrong-questions
PUT    /api/wrong-questions/{id}
DELETE /api/wrong-questions/{id}
PATCH  /api/wrong-questions/{id}/mastery
```

- [ ] **Step 5: Run tests and commit**

```powershell
cd E:\jsp\backend
mvn test -Dtest=WrongQuestionServiceTest
cd E:\jsp
git add backend
git commit -m "feat: add wrong question APIs"
```

---

### Task 8: Resources and Admin Review

**Files:**
- Create: `backend/src/main/java/com/yantu/resource/entity/Resource.java`
- Create: `backend/src/main/java/com/yantu/resource/mapper/ResourceMapper.java`
- Create: `backend/src/main/java/com/yantu/resource/dto/ResourceUploadRequest.java`
- Create: `backend/src/main/java/com/yantu/resource/dto/ResourceStatusRequest.java`
- Create: `backend/src/main/java/com/yantu/resource/vo/ResourceResponse.java`
- Create: `backend/src/main/java/com/yantu/resource/service/ResourceService.java`
- Create: `backend/src/main/java/com/yantu/resource/controller/ResourceController.java`
- Create: `backend/src/main/java/com/yantu/admin/controller/AdminResourceController.java`
- Test: `backend/src/test/java/com/yantu/resource/service/ResourceServiceTest.java`

- [ ] **Step 1: Write resource status tests**

```java
@Test
void rejectRequiresReason() {
    ResourceStatusRequest request = new ResourceStatusRequest("REJECTED", "");

    assertThatThrownBy(() -> resourceService.review(1L, 10L, request))
            .isInstanceOf(BusinessException.class)
            .hasMessage("拒绝原因不能为空");
}

@Test
void studentCanOnlyDownloadApprovedResource() {
    assertThatThrownBy(() -> resourceService.download(2L, false, 10L))
            .isInstanceOf(BusinessException.class)
            .hasMessage("资料不可下载");
}
```

- [ ] **Step 2: Implement upload and review DTOs**

```java
public record ResourceUploadRequest(@NotBlank String title,
                                    @NotBlank String category,
                                    @Size(max = 500) String description) {
}

public record ResourceStatusRequest(@Pattern(regexp = "APPROVED|REJECTED|OFFLINE") String status,
                                    String rejectReason) {
}
```

- [ ] **Step 3: Implement service rules**

Service methods:

```java
public PageResponse<ResourceResponse> listApproved(int page, int size, String keyword, String category);
public PageResponse<ResourceResponse> mine(Long userId, int page, int size, String status);
@Transactional public ResourceResponse upload(Long userId, ResourceUploadRequest request, MultipartFile file);
public ResourceDownload download(Long userId, boolean admin, Long resourceId);
@Transactional public void deleteMine(Long userId, Long resourceId);
@Transactional public ResourceResponse review(Long adminUserId, Long resourceId, ResourceStatusRequest request);
```

Rules:

- Upload creates `PENDING`.
- Normal users only download `APPROVED`.
- Admin can download any status.
- `PENDING -> APPROVED/REJECTED`, `APPROVED -> OFFLINE`.
- Reject requires nonblank `rejectReason`.
- Download count increments with one SQL statement: `download_count = download_count + 1`.

- [ ] **Step 4: Expose resource endpoints**

```text
GET    /api/resources
GET    /api/resources/mine
POST   /api/resources
GET    /api/resources/{id}/download
DELETE /api/resources/{id}
GET    /api/admin/resources
PATCH  /api/admin/resources/{id}/status
```

- [ ] **Step 5: Run tests and commit**

```powershell
cd E:\jsp\backend
mvn test -Dtest=ResourceServiceTest
cd E:\jsp
git add backend
git commit -m "feat: add resource center APIs"
```

---

### Task 9: Statistics and Admin Dashboard

**Files:**
- Create: `backend/src/main/java/com/yantu/statistics/vo/OverviewResponse.java`
- Create: `backend/src/main/java/com/yantu/statistics/vo/DailyMinutesResponse.java`
- Create: `backend/src/main/java/com/yantu/statistics/vo/SubjectMinutesResponse.java`
- Create: `backend/src/main/java/com/yantu/statistics/service/StatisticsService.java`
- Create: `backend/src/main/java/com/yantu/statistics/controller/StatisticsController.java`
- Create: `backend/src/main/java/com/yantu/admin/vo/AdminDashboardResponse.java`
- Create: `backend/src/main/java/com/yantu/admin/controller/AdminDashboardController.java`
- Test: `backend/src/test/java/com/yantu/statistics/service/StatisticsServiceTest.java`

- [ ] **Step 1: Write statistics tests**

```java
@Test
void dailyTrendFillsMissingDatesWithZero() {
    List<DailyMinutesResponse> result = statisticsService.daily(1L, 7);

    assertThat(result).hasSize(7);
    assertThat(result).extracting(DailyMinutesResponse::minutes).contains(0);
}

@Test
void statisticsOnlyCountCompletedRecords() {
    OverviewResponse overview = statisticsService.overview(1L);

    assertThat(overview.todayMinutes()).isEqualTo(60);
}
```

- [ ] **Step 2: Implement statistics methods**

Service methods:

```java
public OverviewResponse overview(Long userId);
public List<DailyMinutesResponse> daily(Long userId, int days);
public List<SubjectMinutesResponse> subjects(Long userId, String range);
public List<DailyCheckinResponse> checkins(Long userId, int days);
public List<PlanProgressResponse> plans(Long userId);
```

Rules:

- Only count `study_record.status = 'COMPLETED'`.
- Week starts Monday.
- Fill missing dates in Java before returning.
- Plan progress caps at 100%.

- [ ] **Step 3: Expose statistics endpoints**

```text
GET /api/statistics/overview
GET /api/statistics/daily?days=7
GET /api/statistics/subjects?range=month
GET /api/statistics/checkins?days=30
GET /api/statistics/plans
```

- [ ] **Step 4: Add admin dashboard**

Expose:

```text
GET /api/admin/dashboard
```

Return:

```java
public record AdminDashboardResponse(long userCount, long resourceCount, long pendingResourceCount, long totalStudyMinutes) {
}
```

- [ ] **Step 5: Run tests and commit**

```powershell
cd E:\jsp\backend
mvn test -Dtest=StatisticsServiceTest
cd E:\jsp
git add backend
git commit -m "feat: add statistics and admin dashboard APIs"
```

---

### Task 10: Frontend Foundation

Status for this pass: not executed. This is intentionally deferred because the current user request is backend-only.

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/index.html`
- Create: `frontend/vite.config.ts`
- Create: `frontend/tsconfig.json`
- Create: `frontend/src/main.ts`
- Create: `frontend/src/App.vue`
- Create: `frontend/src/router/index.ts`
- Create: `frontend/src/stores/auth.ts`
- Create: `frontend/src/api/http.ts`
- Create: `frontend/src/layouts/AuthLayout.vue`
- Create: `frontend/src/layouts/MainLayout.vue`

- [ ] **Step 1: Create frontend package**

Create `package.json`:

```json
{
  "name": "yantu-frontend",
  "version": "2.0.0",
  "private": true,
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vue-tsc --noEmit && vite build",
    "lint": "eslint . --ext .vue,.ts"
  },
  "dependencies": {
    "@element-plus/icons-vue": "^2.3.1",
    "axios": "^1.7.2",
    "echarts": "^5.5.1",
    "element-plus": "^2.7.8",
    "pinia": "^2.2.1",
    "vue": "^3.4.35",
    "vue-router": "^4.4.2"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.1.2",
    "typescript": "^5.5.4",
    "vite": "^5.4.0",
    "vue-tsc": "^2.0.29"
  }
}
```

- [ ] **Step 2: Create app bootstrap**

Create `main.ts`:

```ts
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import { router } from './router'

createApp(App).use(createPinia()).use(router).use(ElementPlus).mount('#app')
```

Create `App.vue`:

```vue
<template>
  <router-view />
</template>
```

- [ ] **Step 3: Add auth store and HTTP client**

Create `src/stores/auth.ts`:

```ts
import { defineStore } from 'pinia'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('accessToken') || '',
    role: localStorage.getItem('role') || '',
    nickname: localStorage.getItem('nickname') || ''
  }),
  actions: {
    setSession(token: string, role: string, nickname: string) {
      this.token = token
      this.role = role
      this.nickname = nickname
      localStorage.setItem('accessToken', token)
      localStorage.setItem('role', role)
      localStorage.setItem('nickname', nickname)
    },
    clear() {
      this.token = ''
      this.role = ''
      this.nickname = ''
      localStorage.clear()
    }
  }
})
```

Create `src/api/http.ts`:

```ts
import axios from 'axios'
import { useAuthStore } from '../stores/auth'

export const http = axios.create({
  baseURL: '/api',
  timeout: 10000
})

http.interceptors.request.use((config) => {
  const auth = useAuthStore()
  if (auth.token) {
    config.headers.Authorization = `Bearer ${auth.token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.response?.status === 401) {
      useAuthStore().clear()
      location.href = '/login'
    }
    return Promise.reject(error)
  }
)
```

- [ ] **Step 4: Add routes and layouts**

Create route records for:

```text
/login
/register
/dashboard
/plans
/checkin
/pomodoro
/wrong-questions
/resources
/resources/mine
/statistics
/profile
/admin/dashboard
/admin/users
/admin/resources
```

Route guard:

```ts
router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.requiresAuth && !auth.token) return '/login'
  if (to.meta.requiresAdmin && auth.role !== 'ADMIN') return '/dashboard'
})
```

- [ ] **Step 5: Build frontend and commit**

```powershell
cd E:\jsp\frontend
npm install
npm run build
cd E:\jsp
git add frontend
git commit -m "feat: create vue frontend foundation"
```

---

### Task 11: Frontend Auth and Dashboard Pages

Status for this pass: not executed. This is intentionally deferred because the current user request is backend-only.

**Files:**
- Create: `frontend/src/api/auth.ts`
- Create: `frontend/src/views/auth/LoginView.vue`
- Create: `frontend/src/views/auth/RegisterView.vue`
- Create: `frontend/src/views/dashboard/DashboardView.vue`
- Create: `frontend/src/views/profile/ProfileView.vue`

- [ ] **Step 1: Add auth API**

```ts
import { http } from './http'

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  userId: number
  username: string
  nickname: string
  role: string
}

export function login(data: LoginRequest) {
  return http.post<unknown, { data: LoginResponse }>('/auth/login', data)
}

export function register(data: { username: string; password: string; nickname: string; email?: string }) {
  return http.post('/auth/register', data)
}
```

- [ ] **Step 2: Implement login view**

`LoginView.vue` must submit username and password, call `login`, save the returned session through `auth.setSession`, then route to `/dashboard`.

Required fields:

```ts
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
```

- [ ] **Step 3: Implement register view**

`RegisterView.vue` must validate username, password, nickname, and optional email, then call `register` and route back to `/login`.

- [ ] **Step 4: Implement dashboard and profile shells**

Dashboard consumes `/statistics/overview` once Task 12 adds statistics API wrappers. Profile consumes `/users/me` and `/users/me` update.

- [ ] **Step 5: Build and commit**

```powershell
cd E:\jsp\frontend
npm run build
cd E:\jsp
git add frontend
git commit -m "feat: add frontend auth and dashboard pages"
```

---

### Task 12: Frontend Business Pages

Status for this pass: not executed. This is intentionally deferred because the current user request is backend-only.

**Files:**
- Create: `frontend/src/api/plans.ts`
- Create: `frontend/src/api/study.ts`
- Create: `frontend/src/api/wrongQuestions.ts`
- Create: `frontend/src/api/resources.ts`
- Create: `frontend/src/api/statistics.ts`
- Create: `frontend/src/views/plan/PlanListView.vue`
- Create: `frontend/src/views/study/CheckinView.vue`
- Create: `frontend/src/views/study/PomodoroView.vue`
- Create: `frontend/src/views/wrong/WrongQuestionView.vue`
- Create: `frontend/src/views/resource/ResourceListView.vue`
- Create: `frontend/src/views/resource/MyResourcesView.vue`
- Create: `frontend/src/views/statistics/StatisticsView.vue`

- [ ] **Step 1: Add API modules**

Each module should wrap exactly one backend area and return typed data. Example:

```ts
import { http } from './http'

export interface Plan {
  id: number
  title: string
  subject: string
  dailyTargetMinutes: number
  startDate: string
  targetDate: string
  status: string
  remark?: string
}

export function listPlans(params: Record<string, unknown>) {
  return http.get<unknown, { data: { records: Plan[]; total: number } }>('/plans', { params })
}

export function createPlan(data: Partial<Plan>) {
  return http.post('/plans', data)
}
```

- [ ] **Step 2: Implement plan page**

Plan page must support list, filter, create, edit, delete, and status change. Use Element Plus `el-table`, `el-form`, `el-dialog`, and `el-pagination`.

- [ ] **Step 3: Implement pomodoro page**

Pomodoro page must load `/study-records/running` on mount and compute remaining seconds from:

```ts
const elapsed = Math.floor((Date.now() - Date.parse(serverTime)) / 1000)
const total = plannedMinutes * 60
const remaining = Math.max(0, total - elapsed)
```

Complete and cancel buttons call the backend APIs.

- [ ] **Step 4: Implement remaining pages**

Pages:

- Checkin: today checkin action and recent 30-day list.
- Wrong questions: filter, create, edit, delete, mastery update, image upload.
- Resources: approved list, upload, mine list, download.
- Statistics: overview cards, daily line chart, subject pie chart, plan progress.

- [ ] **Step 5: Build and commit**

```powershell
cd E:\jsp\frontend
npm run build
cd E:\jsp
git add frontend
git commit -m "feat: add frontend business pages"
```

---

### Task 13: Frontend Admin Pages

Status for this pass: not executed. This is intentionally deferred because the current user request is backend-only.

**Files:**
- Create: `frontend/src/api/admin.ts`
- Create: `frontend/src/views/admin/AdminDashboardView.vue`
- Create: `frontend/src/views/admin/AdminUsersView.vue`
- Create: `frontend/src/views/admin/AdminResourcesView.vue`

- [ ] **Step 1: Add admin API wrappers**

```ts
import { http } from './http'

export function adminDashboard() {
  return http.get('/admin/dashboard')
}

export function adminUsers(params: Record<string, unknown>) {
  return http.get('/admin/users', { params })
}

export function updateUserStatus(id: number, status: 'ACTIVE' | 'DISABLED') {
  return http.patch(`/admin/users/${id}/status`, { status })
}

export function adminResources(params: Record<string, unknown>) {
  return http.get('/admin/resources', { params })
}

export function reviewResource(id: number, status: 'APPROVED' | 'REJECTED' | 'OFFLINE', rejectReason?: string) {
  return http.patch(`/admin/resources/${id}/status`, { status, rejectReason })
}
```

- [ ] **Step 2: Implement admin dashboard**

Show user count, resource count, pending resource count, and total study minutes from `/admin/dashboard`.

- [ ] **Step 3: Implement admin users**

Use `el-table` with keyword/status filters. Disable action must call `updateUserStatus`; hide or disable the current admin's own disable button in the UI, while relying on backend enforcement.

- [ ] **Step 4: Implement admin resources**

Use `el-table` with status filter. Approve, reject, and offline actions call `reviewResource`; reject opens a dialog requiring reject reason.

- [ ] **Step 5: Build and commit**

```powershell
cd E:\jsp\frontend
npm run build
cd E:\jsp
git add frontend
git commit -m "feat: add frontend admin pages"
```

---

### Task 14: Documentation, Cleanup, and Final Verification

**Files:**
- Modify: `README.md`
- Create: `docs/springboot-vue3-api.md`
- Create: `docs/springboot-vue3-deployment.md`
- Modify: `.gitignore`

- [ ] **Step 1: Update `.gitignore`**

Ensure these entries exist:

```gitignore
backend/target/
frontend/node_modules/
frontend/dist/
.env
.env.local
uploads/
```

- [ ] **Step 2: Write API document**

Create `docs/springboot-vue3-api.md` with:

````markdown
# Spring Boot Vue 3 API

Base URL: `/api`

Authentication: `Authorization: Bearer <accessToken>`

Response shape:

```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "traceId": null
}
```

Modules: auth, users, plans, study records, checkins, wrong questions, resources, statistics, admin.
````

- [ ] **Step 3: Write deployment document**

Create `docs/springboot-vue3-deployment.md` with:

```markdown
# Spring Boot Vue 3 Deployment

1. Create MySQL database with `backend/src/main/resources/db/schema.sql`.
2. Configure backend datasource and `yantu.upload.root`.
3. Build backend with `mvn clean package`.
4. Build frontend with `npm run build`.
5. Serve frontend `dist/` through Nginx or another static server.
6. Proxy `/api` to backend port `8081`.
```

- [ ] **Step 4: Update README**

README must explain:

- Legacy JSP/Servlet implementation is retained during migration.
- New backend lives in `backend/`.
- New frontend lives in `frontend/`.
- Old data is not migrated.
- Verification commands for backend and frontend.

- [ ] **Step 5: Run final verification**

```powershell
cd E:\jsp\backend
mvn clean test
mvn clean package

cd E:\jsp\frontend
npm run build
```

Expected:

- Backend tests pass.
- Backend package succeeds.
- Frontend TypeScript check and Vite build succeed.

- [ ] **Step 6: Commit docs**

```powershell
cd E:\jsp
git add .gitignore README.md docs
git commit -m "docs: document spring boot vue3 migration"
```

---

## Execution Guidance

Use one of these execution modes:

- Subagent-driven: dispatch one fresh worker per task, review after each task, and keep commits small.
- Inline execution: execute tasks in this session with checkpoints after each task.

Do not implement frontend pages before the matching backend API exists unless the page uses a temporary typed mock that is removed in the same task.

Do not delete legacy `src/` until the new `backend/` and `frontend/` pass final verification and the user approves cleanup.
