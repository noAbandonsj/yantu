# System Settings Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build database-backed personal system settings for subjects, default study preferences, background music, and theme selection.

**Architecture:** Add a focused Spring Boot `settings` module backed by a new `system_setting` table with one row per user. Add a Vue settings API module, Pinia settings store, `/settings` view, background music controller, and wire the existing subject inputs to settings-backed suggestions while preserving free typing.

**Tech Stack:** JDK 17, Spring Boot 3.3.2, MyBatis-Plus 3.5.7, MySQL 8 JSON, Vue 3.4, TypeScript 5, Pinia, Vue Router 4, Element Plus 2.7, Axios.

---

## File Structure

Backend files:

- Create: `backend/src/main/java/com/yantu/settings/entity/SystemSetting.java` — MyBatis-Plus entity for `system_setting`.
- Create: `backend/src/main/java/com/yantu/settings/mapper/SystemSettingMapper.java` — mapper with `selectByUserId`.
- Create: `backend/src/main/java/com/yantu/settings/dto/SystemSettingRequest.java` — validated request body.
- Create: `backend/src/main/java/com/yantu/settings/vo/SystemSettingResponse.java` — response object used by frontend.
- Create: `backend/src/main/java/com/yantu/settings/service/SystemSettingService.java` — default settings, normalization, validation, JSON serialization, upsert.
- Create: `backend/src/main/java/com/yantu/settings/controller/SystemSettingController.java` — `GET /api/settings`, `PUT /api/settings`.
- Create: `backend/src/test/java/com/yantu/settings/service/SystemSettingServiceTest.java` — service unit tests.
- Modify: `backend/src/main/resources/db/schema.sql` — add `system_setting`.
- Modify: `backend/src/main/resources/db/seed-dev.sql` — insert default settings for development accounts.
- Modify: `backend/src/test/java/com/yantu/db/SchemaScriptTest.java` — assert schema contains the new table.
- Modify: `backend/src/test/java/com/yantu/web/ControllerContractTest.java` — assert settings routes use current authenticated user.

Frontend files:

- Create: `frontend/src/api/settings.ts` — typed API wrapper.
- Create: `frontend/src/stores/settings.ts` — Pinia store for settings state, persistence calls, and theme sync.
- Create: `frontend/src/composables/useBackgroundMusic.ts` — singleton background music controller.
- Create: `frontend/src/views/settings/SystemSettingsView.vue` — settings page.
- Create generated assets: `frontend/public/audio/rain.wav`, `frontend/public/audio/lofi.wav`, `frontend/public/audio/library.wav`.
- Modify: `frontend/src/router/index.ts` — add `/settings`.
- Modify: `frontend/src/layouts/MainLayout.vue` — add menu entry, dropdown entry, settings load, music start/manual play button.
- Modify: `frontend/src/views/plan/PlanListView.vue` — subject select uses settings suggestions/default.
- Modify: `frontend/src/views/study/PomodoroView.vue` — subject select and default minutes use settings.
- Modify: `frontend/src/views/wrong/WrongQuestionView.vue` — subject filter/form use settings suggestions/default.
- Modify: `frontend/src/stores/auth.ts` — precise localStorage cleanup so theme/settings keys are not cleared.

Docs:

- Modify: `docs/springboot-vue3-api.md` — add `/api/settings`.
- Modify: `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md` — add settings feature, route, table.
- Modify: `AGENTS.md` — add table and settings constraints after implementation.

---

### Task 1: Database Schema And Seed Data

**Files:**
- Modify: `backend/src/main/resources/db/schema.sql`
- Modify: `backend/src/main/resources/db/seed-dev.sql`
- Modify: `backend/src/test/java/com/yantu/db/SchemaScriptTest.java`

- [ ] **Step 1: Write the failing schema test**

Add this assertion to `SchemaScriptTest.schemaContainsRequiredTables()`:

```java
assertThat(sql).contains("CREATE TABLE system_setting");
assertThat(sql).contains("UNIQUE KEY uk_system_setting_user");
```

- [ ] **Step 2: Run the schema test and verify it fails**

Run:

```powershell
cd backend
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -Dtest=SchemaScriptTest test
```

Expected: test fails because `schema.sql` does not contain `CREATE TABLE system_setting`.

- [ ] **Step 3: Add the `system_setting` table**

Append this table after `sys_user` and before business tables in `backend/src/main/resources/db/schema.sql`:

```sql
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
  CONSTRAINT ck_system_setting_music CHECK (music_id IN ('none','rain','lofi','library')),
  CONSTRAINT ck_system_setting_theme CHECK (theme IN ('ink','night','grid','sakura'))
) ENGINE=InnoDB;
```

- [ ] **Step 4: Seed settings for development users**

In `backend/src/main/resources/db/seed-dev.sql`, after user seed rows, add:

```sql
INSERT INTO system_setting
  (user_id, subjects_json, default_subject, music_id, music_enabled, default_pomodoro_minutes, theme)
SELECT id, JSON_ARRAY('数学', '英语', '政治', '专业课'), '数学', 'none', 0, 25, 'ink'
FROM sys_user
WHERE username IN ('admin', 'student1', 'student2')
ON DUPLICATE KEY UPDATE
  subjects_json = VALUES(subjects_json),
  default_subject = VALUES(default_subject),
  music_id = VALUES(music_id),
  music_enabled = VALUES(music_enabled),
  default_pomodoro_minutes = VALUES(default_pomodoro_minutes),
  theme = VALUES(theme);
```

- [ ] **Step 5: Run the schema test and verify it passes**

Run:

```powershell
cd backend
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -Dtest=SchemaScriptTest test
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 6: Commit**

```powershell
git add backend/src/main/resources/db/schema.sql backend/src/main/resources/db/seed-dev.sql backend/src/test/java/com/yantu/db/SchemaScriptTest.java
git commit -m "feat(settings): add system setting schema"
```

---

### Task 2: Backend Settings Module

**Files:**
- Create: `backend/src/main/java/com/yantu/settings/entity/SystemSetting.java`
- Create: `backend/src/main/java/com/yantu/settings/mapper/SystemSettingMapper.java`
- Create: `backend/src/main/java/com/yantu/settings/dto/SystemSettingRequest.java`
- Create: `backend/src/main/java/com/yantu/settings/vo/SystemSettingResponse.java`
- Create: `backend/src/main/java/com/yantu/settings/service/SystemSettingService.java`
- Test: `backend/src/test/java/com/yantu/settings/service/SystemSettingServiceTest.java`

- [ ] **Step 1: Write failing service tests**

Create `backend/src/test/java/com/yantu/settings/service/SystemSettingServiceTest.java`:

```java
package com.yantu.settings.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.settings.dto.SystemSettingRequest;
import com.yantu.settings.entity.SystemSetting;
import com.yantu.settings.mapper.SystemSettingMapper;
import com.yantu.settings.vo.SystemSettingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class SystemSettingServiceTest {
    @Mock
    private SystemSettingMapper settingMapper;

    private SystemSettingService service;

    @BeforeEach
    void setUp() {
        service = new SystemSettingService(settingMapper, new ObjectMapper());
    }

    @Test
    void returnsDefaultsWhenUserHasNoSettings() {
        when(settingMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        SystemSettingResponse response = service.get(9L);

        assertThat(response.subjects()).containsExactly("数学", "英语", "政治", "专业课");
        assertThat(response.defaultSubject()).isEqualTo("数学");
        assertThat(response.musicId()).isEqualTo("none");
        assertThat(response.musicEnabled()).isFalse();
        assertThat(response.defaultPomodoroMinutes()).isEqualTo(25);
        assertThat(response.theme()).isEqualTo("ink");
    }

    @Test
    void savesNormalizedSettingsForCurrentUser() {
        when(settingMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        SystemSettingRequest request = new SystemSettingRequest(
                List.of(" 数学 ", "英语", "数学"),
                "数学",
                "rain",
                true,
                45,
                "night"
        );

        SystemSettingResponse response = service.save(7L, request);

        ArgumentCaptor<SystemSetting> captor = ArgumentCaptor.forClass(SystemSetting.class);
        verify(settingMapper).insert(captor.capture());
        SystemSetting saved = captor.getValue();
        assertThat(saved.getUserId()).isEqualTo(7L);
        assertThat(saved.getSubjectsJson()).isEqualTo("[\"数学\",\"英语\"]");
        assertThat(response.subjects()).containsExactly("数学", "英语");
        assertThat(response.defaultSubject()).isEqualTo("数学");
        assertThat(response.musicId()).isEqualTo("rain");
        assertThat(response.musicEnabled()).isTrue();
        assertThat(response.defaultPomodoroMinutes()).isEqualTo(45);
        assertThat(response.theme()).isEqualTo("night");
    }

    @Test
    void rejectsDefaultSubjectOutsideSubjectList() {
        SystemSettingRequest request = new SystemSettingRequest(
                List.of("数学", "英语"),
                "政治",
                "none",
                false,
                25,
                "ink"
        );

        assertThatThrownBy(() -> service.save(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("默认科目必须存在于科目列表中");
    }

    @Test
    void rejectsIllegalMusicId() {
        SystemSettingRequest request = validRequest("bad-music", "ink");

        assertThatThrownBy(() -> service.save(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("音乐选项不存在");
    }

    @Test
    void rejectsIllegalTheme() {
        SystemSettingRequest request = validRequest("none", "blue");

        assertThatThrownBy(() -> service.save(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("主题不存在");
    }

    private SystemSettingRequest validRequest(String musicId, String theme) {
        return new SystemSettingRequest(List.of("数学"), "数学", musicId, false, 25, theme);
    }
}
```

- [ ] **Step 2: Run tests and verify compilation fails**

Run:

```powershell
cd backend
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -Dtest=SystemSettingServiceTest test
```

Expected: compilation fails because `com.yantu.settings` classes do not exist.

- [ ] **Step 3: Create the entity**

Create `backend/src/main/java/com/yantu/settings/entity/SystemSetting.java`:

```java
package com.yantu.settings.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("system_setting")
public class SystemSetting {
    private Long id;
    private Long userId;
    private String subjectsJson;
    private String defaultSubject;
    private String musicId;
    private Boolean musicEnabled;
    private Integer defaultPomodoroMinutes;
    private String theme;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

- [ ] **Step 4: Create the mapper**

Create `backend/src/main/java/com/yantu/settings/mapper/SystemSettingMapper.java`:

```java
package com.yantu.settings.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yantu.settings.entity.SystemSetting;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SystemSettingMapper extends BaseMapper<SystemSetting> {
}
```

- [ ] **Step 5: Create DTO and VO records**

Create `backend/src/main/java/com/yantu/settings/dto/SystemSettingRequest.java`:

```java
package com.yantu.settings.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SystemSettingRequest(
        @NotEmpty List<@NotBlank @Size(max = 30) String> subjects,
        @Size(max = 30) String defaultSubject,
        @NotBlank @Size(max = 50) String musicId,
        @NotNull Boolean musicEnabled,
        @NotNull @Min(1) @Max(180) Integer defaultPomodoroMinutes,
        @NotBlank @Size(max = 30) String theme
) {
}
```

Create `backend/src/main/java/com/yantu/settings/vo/SystemSettingResponse.java`:

```java
package com.yantu.settings.vo;

import java.util.List;

public record SystemSettingResponse(
        List<String> subjects,
        String defaultSubject,
        String musicId,
        Boolean musicEnabled,
        Integer defaultPomodoroMinutes,
        String theme
) {
}
```

- [ ] **Step 6: Create the service**

Create `backend/src/main/java/com/yantu/settings/service/SystemSettingService.java`:

```java
package com.yantu.settings.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.settings.dto.SystemSettingRequest;
import com.yantu.settings.entity.SystemSetting;
import com.yantu.settings.mapper.SystemSettingMapper;
import com.yantu.settings.vo.SystemSettingResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class SystemSettingService {
    private static final List<String> DEFAULT_SUBJECTS = List.of("数学", "英语", "政治", "专业课");
    private static final Set<String> MUSIC_IDS = Set.of("none", "rain", "lofi", "library");
    private static final Set<String> THEMES = Set.of("ink", "night", "grid", "sakura");

    private final SystemSettingMapper settingMapper;
    private final ObjectMapper objectMapper;

    public SystemSettingService(SystemSettingMapper settingMapper, ObjectMapper objectMapper) {
        this.settingMapper = settingMapper;
        this.objectMapper = objectMapper;
    }

    public SystemSettingResponse get(Long userId) {
        SystemSetting setting = findByUserId(userId);
        if (setting == null) {
            return defaults();
        }
        return toResponse(setting);
    }

    @Transactional
    public SystemSettingResponse save(Long userId, SystemSettingRequest request) {
        Normalized normalized = normalize(request);
        SystemSetting setting = findByUserId(userId);
        if (setting == null) {
            setting = new SystemSetting();
            setting.setUserId(userId);
            fill(setting, normalized);
            settingMapper.insert(setting);
        } else {
            fill(setting, normalized);
            settingMapper.updateById(setting);
        }
        return new SystemSettingResponse(
                normalized.subjects(),
                normalized.defaultSubject(),
                normalized.musicId(),
                normalized.musicEnabled(),
                normalized.defaultPomodoroMinutes(),
                normalized.theme()
        );
    }

    private SystemSetting findByUserId(Long userId) {
        return settingMapper.selectOne(new LambdaQueryWrapper<SystemSetting>()
                .eq(SystemSetting::getUserId, userId));
    }

    private SystemSettingResponse defaults() {
        return new SystemSettingResponse(DEFAULT_SUBJECTS, "数学", "none", false, 25, "ink");
    }

    private void fill(SystemSetting setting, Normalized normalized) {
        setting.setSubjectsJson(writeSubjects(normalized.subjects()));
        setting.setDefaultSubject(normalized.defaultSubject());
        setting.setMusicId(normalized.musicId());
        setting.setMusicEnabled(normalized.musicEnabled());
        setting.setDefaultPomodoroMinutes(normalized.defaultPomodoroMinutes());
        setting.setTheme(normalized.theme());
    }

    private Normalized normalize(SystemSettingRequest request) {
        LinkedHashSet<String> uniqueSubjects = new LinkedHashSet<>();
        for (String raw : request.subjects()) {
            String subject = raw == null ? "" : raw.trim();
            if (!StringUtils.hasText(subject)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "科目不能为空");
            }
            if (subject.length() > 30) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "科目不能超过30个字符");
            }
            uniqueSubjects.add(subject);
        }
        if (uniqueSubjects.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "至少保留一个科目");
        }
        List<String> subjects = new ArrayList<>(uniqueSubjects);

        String defaultSubject = StringUtils.hasText(request.defaultSubject())
                ? request.defaultSubject().trim()
                : subjects.get(0);
        if (!subjects.contains(defaultSubject)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "默认科目必须存在于科目列表中");
        }
        if (!MUSIC_IDS.contains(request.musicId())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "音乐选项不存在");
        }
        if (!THEMES.contains(request.theme())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "主题不存在");
        }
        return new Normalized(subjects, defaultSubject, request.musicId(), request.musicEnabled(),
                request.defaultPomodoroMinutes(), request.theme());
    }

    private SystemSettingResponse toResponse(SystemSetting setting) {
        List<String> subjects = readSubjects(setting.getSubjectsJson());
        String defaultSubject = StringUtils.hasText(setting.getDefaultSubject())
                ? setting.getDefaultSubject()
                : subjects.get(0);
        return new SystemSettingResponse(subjects, defaultSubject, setting.getMusicId(),
                setting.getMusicEnabled(), setting.getDefaultPomodoroMinutes(), setting.getTheme());
    }

    private String writeSubjects(List<String> subjects) {
        try {
            return objectMapper.writeValueAsString(subjects);
        } catch (JsonProcessingException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "系统设置序列化失败");
        }
    }

    private List<String> readSubjects(String json) {
        try {
            List<String> subjects = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            return subjects.isEmpty() ? DEFAULT_SUBJECTS : subjects;
        } catch (JsonProcessingException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "系统设置解析失败");
        }
    }

    private record Normalized(List<String> subjects, String defaultSubject, String musicId,
                              Boolean musicEnabled, Integer defaultPomodoroMinutes, String theme) {
    }
}
```

- [ ] **Step 7: Run service tests and verify they pass**

Run:

```powershell
cd backend
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -Dtest=SystemSettingServiceTest test
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 8: Commit**

```powershell
git add backend/src/main/java/com/yantu/settings backend/src/test/java/com/yantu/settings/service/SystemSettingServiceTest.java
git commit -m "feat(settings): add backend settings service"
```

---

### Task 3: Backend Settings API Contract

**Files:**
- Create: `backend/src/main/java/com/yantu/settings/controller/SystemSettingController.java`
- Modify: `backend/src/test/java/com/yantu/web/ControllerContractTest.java`

- [ ] **Step 1: Add failing controller contract tests**

Modify `ControllerContractTest`:

```java
import com.yantu.settings.controller.SystemSettingController;
import com.yantu.settings.dto.SystemSettingRequest;
import com.yantu.settings.service.SystemSettingService;
import com.yantu.settings.vo.SystemSettingResponse;

import java.util.List;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
```

In `setUp()`, add a field and controller:

```java
private SystemSettingService settingService;

// inside setUp()
settingService = mock(SystemSettingService.class);

mockMvc = MockMvcBuilders.standaloneSetup(
                new com.yantu.resource.controller.ResourceController(resourceService),
                new WrongQuestionController(wrongQuestionService),
                new AdminUserController(userService),
                new AdminResourceController(resourceService),
                new SystemSettingController(settingService))
        .setCustomArgumentResolvers(loginUserResolver())
        .build();
```

Add tests:

```java
@Test
void settingsRoutesUseAuthenticatedUser() throws Exception {
    when(settingService.get(2L)).thenReturn(new SystemSettingResponse(
            List.of("数学", "英语"), "数学", "none", false, 25, "ink"));

    mockMvc.perform(get("/api/settings"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.defaultSubject").value("数学"));

    verify(settingService).get(2L);
}

@Test
void settingsUpdateAcceptsFrontendPayload() throws Exception {
    when(settingService.save(eq(2L), any(SystemSettingRequest.class)))
            .thenReturn(new SystemSettingResponse(List.of("数学", "英语"), "英语", "rain", true, 45, "night"));

    mockMvc.perform(put("/api/settings")
                    .contentType("application/json")
                    .content("""
                            {
                              "subjects": ["数学", "英语"],
                              "defaultSubject": "英语",
                              "musicId": "rain",
                              "musicEnabled": true,
                              "defaultPomodoroMinutes": 45,
                              "theme": "night"
                            }
                            """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.musicId").value("rain"))
            .andExpect(jsonPath("$.data.theme").value("night"));

    verify(settingService).save(eq(2L), argThat(req -> req.subjects().contains("英语")
            && req.defaultPomodoroMinutes().equals(45)
            && req.musicEnabled()));
}
```

- [ ] **Step 2: Run contract tests and verify compilation fails**

Run:

```powershell
cd backend
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -Dtest=ControllerContractTest test
```

Expected: compilation fails because `SystemSettingController` does not exist.

- [ ] **Step 3: Create the controller**

Create `backend/src/main/java/com/yantu/settings/controller/SystemSettingController.java`:

```java
package com.yantu.settings.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.security.LoginUser;
import com.yantu.settings.dto.SystemSettingRequest;
import com.yantu.settings.service.SystemSettingService;
import com.yantu.settings.vo.SystemSettingResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class SystemSettingController {
    private final SystemSettingService settingService;

    public SystemSettingController(SystemSettingService settingService) {
        this.settingService = settingService;
    }

    @GetMapping
    public ApiResponse<SystemSettingResponse> get(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(settingService.get(user.id()));
    }

    @PutMapping
    public ApiResponse<SystemSettingResponse> save(@AuthenticationPrincipal LoginUser user,
                                                   @Valid @RequestBody SystemSettingRequest request) {
        return ApiResponse.success(settingService.save(user.id(), request));
    }
}
```

- [ ] **Step 4: Run contract tests and verify they pass**

Run:

```powershell
cd backend
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -Dtest=ControllerContractTest test
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 5: Run backend tests**

Run:

```powershell
cd backend
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn test
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 6: Commit**

```powershell
git add backend/src/main/java/com/yantu/settings/controller/SystemSettingController.java backend/src/test/java/com/yantu/web/ControllerContractTest.java
git commit -m "feat(settings): expose settings api"
```

---

### Task 4: Frontend Settings API, Store, And Music Controller

**Files:**
- Create: `frontend/src/api/settings.ts`
- Create: `frontend/src/stores/settings.ts`
- Create: `frontend/src/composables/useBackgroundMusic.ts`
- Create generated assets: `frontend/public/audio/rain.wav`, `frontend/public/audio/lofi.wav`, `frontend/public/audio/library.wav`
- Modify: `frontend/src/main.ts`
- Modify: `frontend/src/stores/auth.ts`

- [ ] **Step 1: Create the settings API wrapper**

Create `frontend/src/api/settings.ts`:

```ts
import { http, unwrap, type ApiResponse } from './http'
import type { ThemeName } from '../stores/theme'

export type MusicId = 'none' | 'rain' | 'lofi' | 'library'

export interface SystemSettings {
  subjects: string[]
  defaultSubject: string
  musicId: MusicId
  musicEnabled: boolean
  defaultPomodoroMinutes: number
  theme: ThemeName
}

export const defaultSettings: SystemSettings = {
  subjects: ['数学', '英语', '政治', '专业课'],
  defaultSubject: '数学',
  musicId: 'none',
  musicEnabled: false,
  defaultPomodoroMinutes: 25,
  theme: 'ink'
}

export const musicOptions: Array<{ id: MusicId; name: string; desc: string }> = [
  { id: 'none', name: '无音乐', desc: '进入系统后保持安静' },
  { id: 'rain', name: '雨声自习室', desc: '低频雨声，适合长时间阅读' },
  { id: 'lofi', name: '轻音乐专注', desc: '柔和节拍，适合刷题' },
  { id: 'library', name: '图书馆白噪音', desc: '轻微环境声，适合背诵' }
]

export function getSettings() {
  return unwrap<SystemSettings>(http.get<unknown, ApiResponse<SystemSettings>>('/settings'))
}

export function saveSettings(data: SystemSettings) {
  return unwrap<SystemSettings>(http.put<unknown, ApiResponse<SystemSettings>>('/settings', data))
}
```

- [ ] **Step 2: Create the settings store**

Create `frontend/src/stores/settings.ts`:

```ts
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { defaultSettings, getSettings, saveSettings, type SystemSettings } from '../api/settings'
import { useThemeStore } from './theme'

export const useSettingsStore = defineStore('settings', () => {
  const loaded = ref(false)
  const loading = ref(false)
  const saving = ref(false)
  const settings = ref<SystemSettings>({ ...defaultSettings, subjects: [...defaultSettings.subjects] })
  let loadPromise: Promise<void> | null = null

  const subjects = computed(() => settings.value.subjects)
  const defaultSubject = computed(() => settings.value.defaultSubject)
  const defaultPomodoroMinutes = computed(() => settings.value.defaultPomodoroMinutes)

  function apply(next: SystemSettings) {
    settings.value = { ...next, subjects: [...next.subjects] }
    useThemeStore().setTheme(next.theme)
  }

  async function load() {
    if (loaded.value) return
    if (loadPromise) return loadPromise
    loadPromise = (async () => {
      loading.value = true
      try {
        const data = await getSettings()
        apply(data)
        loaded.value = true
      } catch {
        ElMessage.error('系统设置加载失败')
      } finally {
        loading.value = false
        loadPromise = null
      }
    })()
    return loadPromise
  }

  async function save(next: SystemSettings) {
    saving.value = true
    try {
      const data = await saveSettings(next)
      apply(data)
      loaded.value = true
      ElMessage.success('系统设置已保存')
      return data
    } catch (err: unknown) {
      const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '系统设置保存失败'
      ElMessage.error(message)
      throw err
    } finally {
      saving.value = false
    }
  }

  return { loaded, loading, saving, settings, subjects, defaultSubject, defaultPomodoroMinutes, load, save, apply }
})
```

- [ ] **Step 3: Generate local audio assets without external downloads**

Run this PowerShell command from the repository root:

```powershell
@'
const fs = require('fs');
const path = require('path');
const outDir = path.join(process.cwd(), 'frontend', 'public', 'audio');
fs.mkdirSync(outDir, { recursive: true });

function writeWav(name, fn) {
  const sampleRate = 22050;
  const seconds = 2;
  const samples = sampleRate * seconds;
  const data = Buffer.alloc(samples * 2);
  let seed = 12345;
  function noise() {
    seed = (seed * 1103515245 + 12345) & 0x7fffffff;
    return (seed / 0x7fffffff) * 2 - 1;
  }
  for (let i = 0; i < samples; i++) {
    const t = i / sampleRate;
    const value = Math.max(-1, Math.min(1, fn(t, noise)));
    data.writeInt16LE(Math.floor(value * 32767), i * 2);
  }
  const header = Buffer.alloc(44);
  header.write('RIFF', 0);
  header.writeUInt32LE(36 + data.length, 4);
  header.write('WAVE', 8);
  header.write('fmt ', 12);
  header.writeUInt32LE(16, 16);
  header.writeUInt16LE(1, 20);
  header.writeUInt16LE(1, 22);
  header.writeUInt32LE(sampleRate, 24);
  header.writeUInt32LE(sampleRate * 2, 28);
  header.writeUInt16LE(2, 32);
  header.writeUInt16LE(16, 34);
  header.write('data', 36);
  header.writeUInt32LE(data.length, 40);
  fs.writeFileSync(path.join(outDir, `${name}.wav`), Buffer.concat([header, data]));
}

writeWav('rain', (t, noise) => 0.12 * noise() + 0.04 * Math.sin(2 * Math.PI * 310 * t));
writeWav('lofi', (t) => 0.18 * Math.sin(2 * Math.PI * 220 * t) + 0.08 * Math.sin(2 * Math.PI * 330 * t));
writeWav('library', (t, noise) => 0.05 * noise() + 0.06 * Math.sin(2 * Math.PI * 120 * t));
'@ | node
```

Expected: files exist at `frontend/public/audio/rain.wav`, `frontend/public/audio/lofi.wav`, and `frontend/public/audio/library.wav`.

- [ ] **Step 4: Create the background music composable**

Create `frontend/src/composables/useBackgroundMusic.ts`:

```ts
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useSettingsStore } from '../stores/settings'
import type { MusicId } from '../api/settings'

const audioPaths: Record<Exclude<MusicId, 'none'>, string> = {
  rain: '/audio/rain.wav',
  lofi: '/audio/lofi.wav',
  library: '/audio/library.wav'
}

const audio = typeof Audio !== 'undefined' ? new Audio() : null
const blocked = ref(false)
const playing = ref(false)
let watcherStarted = false

if (audio) {
  audio.loop = true
  audio.volume = 0.45
}

export function useBackgroundMusic() {
  const settings = useSettingsStore()

  const canPlay = computed(() =>
    settings.settings.musicEnabled && settings.settings.musicId !== 'none'
  )

  async function play() {
    if (!audio || !canPlay.value) return
    const musicId = settings.settings.musicId as Exclude<MusicId, 'none'>
    const nextSrc = audioPaths[musicId]
    if (!audio.src.endsWith(nextSrc)) {
      audio.src = nextSrc
      audio.load()
    }
    try {
      await audio.play()
      playing.value = true
      blocked.value = false
    } catch {
      playing.value = false
      blocked.value = true
    }
  }

  function stop() {
    if (!audio) return
    audio.pause()
    audio.currentTime = 0
    playing.value = false
    blocked.value = false
  }

  async function retryFromUserGesture() {
    await play()
    if (playing.value) ElMessage.success('背景音乐已播放')
  }

  if (!watcherStarted) {
    watcherStarted = true
    watch(
      () => [settings.settings.musicEnabled, settings.settings.musicId],
      () => {
        if (canPlay.value) play()
        else stop()
      }
    )
  }

  return { blocked, playing, canPlay, play, stop, retryFromUserGesture }
}
```

- [ ] **Step 5: Initialize settings store in `main.ts`**

Keep the existing theme initialization, and add no network request in `main.ts`. The settings store loads in `MainLayout` after auth is available. Confirm `main.ts` remains:

```ts
// Initialise the active theme before mount so the first paint is correct.
useThemeStore()
```

- [ ] **Step 6: Make logout preserve theme and settings-related localStorage keys**

Modify `frontend/src/stores/auth.ts`:

```ts
clear() {
  this.token = ''
  this.role = ''
  this.nickname = ''
  localStorage.removeItem('accessToken')
  localStorage.removeItem('role')
  localStorage.removeItem('nickname')
}
```

- [ ] **Step 7: Run frontend build**

Run:

```powershell
cd frontend
npm run build
```

Expected: `vue-tsc --noEmit && vite build` succeeds.

- [ ] **Step 8: Commit**

```powershell
git add frontend/src/api/settings.ts frontend/src/stores/settings.ts frontend/src/composables/useBackgroundMusic.ts frontend/public/audio frontend/src/stores/auth.ts
git commit -m "feat(settings): add frontend settings store"
```

---

### Task 5: Settings Page And Navigation

**Files:**
- Create: `frontend/src/views/settings/SystemSettingsView.vue`
- Modify: `frontend/src/router/index.ts`
- Modify: `frontend/src/layouts/MainLayout.vue`

- [ ] **Step 1: Add route**

Modify `frontend/src/router/index.ts` inside authenticated children:

```ts
{
  path: 'settings',
  name: 'settings',
  component: () => import('../views/settings/SystemSettingsView.vue')
},
```

- [ ] **Step 2: Update layout navigation and load settings**

Modify imports in `frontend/src/layouts/MainLayout.vue`:

```ts
import { computed, ref, onMounted, onUnmounted } from 'vue'
import {
  Odometer, Document, Calendar, Timer, EditPen, FolderOpened, Folder,
  DataLine, Setting, CaretBottom, Fold, Expand, Brush, Headset
} from '@element-plus/icons-vue'
import { useSettingsStore } from '../stores/settings'
import { useBackgroundMusic } from '../composables/useBackgroundMusic'
```

Add store and music setup:

```ts
const settings = useSettingsStore()
const {
  blocked: musicBlocked,
  play: playMusic,
  stop: stopMusic,
  retryFromUserGesture
} = useBackgroundMusic()

onMounted(async () => {
  loadRunning()
  await settings.load()
  playMusic()
})
onUnmounted(() => {
  stopTick()
  stopMusic()
})
```

Replace the previous `onMounted(loadRunning)` and `onUnmounted(stopTick)` calls.

Add a side menu item after statistics:

```vue
<el-menu-item index="/settings"><el-icon><Setting /></el-icon><template #title>系统设置</template></el-menu-item>
```

Add a manual play button in `header__right` before the theme button:

```vue
<el-tooltip v-if="musicBlocked" content="播放背景音乐" placement="bottom">
  <el-button class="icon-btn" circle @click="retryFromUserGesture">
    <el-icon><Headset /></el-icon>
  </el-button>
</el-tooltip>
```

Add user dropdown item:

```vue
<el-dropdown-item command="settings">系统设置</el-dropdown-item>
```

Update command handling:

```ts
if (command === 'profile') router.push('/profile')
else if (command === 'settings') router.push('/settings')
else if (command === 'theme') router.push('/settings')
else if (command === 'logout') {
  stopMusic()
  auth.clear()
  router.push('/login')
}
```

- [ ] **Step 3: Create settings view**

Create `frontend/src/views/settings/SystemSettingsView.vue`:

```vue
<template>
  <div class="page">
    <PageHeader title="系统设置" subtitle="管理科目、音乐、学习偏好和界面外观" />

    <el-card shadow="never" v-loading="settings.loading">
      <el-form label-width="120px">
        <section class="section">
          <div class="section__head">
            <h2>学习科目</h2>
            <el-button size="small" @click="addSubject">新增科目</el-button>
          </div>
          <div class="subject-list">
            <div v-for="(_subject, index) in form.subjects" :key="index" class="subject-row">
              <el-input v-model="form.subjects[index]" maxlength="30" show-word-limit />
              <el-button :disabled="form.subjects.length <= 1" @click="removeSubject(index)">删除</el-button>
            </div>
          </div>
        </section>

        <el-divider />

        <section class="section">
          <div class="section__head"><h2>默认偏好</h2></div>
          <el-form-item label="默认科目">
            <el-select v-model="form.defaultSubject" filterable>
              <el-option v-for="subject in normalizedSubjects" :key="subject" :label="subject" :value="subject" />
            </el-select>
          </el-form-item>
          <el-form-item label="番茄钟时长">
            <el-input-number v-model="form.defaultPomodoroMinutes" :min="1" :max="180" />
            <span class="unit">分钟</span>
          </el-form-item>
        </section>

        <el-divider />

        <section class="section">
          <div class="section__head"><h2>音乐</h2></div>
          <el-form-item label="背景音乐">
            <el-select v-model="form.musicId">
              <el-option v-for="item in musicOptions" :key="item.id" :label="item.name" :value="item.id">
                <span>{{ item.name }}</span>
                <span class="option-desc">{{ item.desc }}</span>
              </el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="进入系统播放">
            <el-switch v-model="form.musicEnabled" :disabled="form.musicId === 'none'" />
          </el-form-item>
          <el-alert
            v-if="musicBlocked"
            type="warning"
            show-icon
            :closable="false"
            title="浏览器阻止了自动播放，请点击右上角耳机按钮播放背景音乐。"
          />
        </section>

        <el-divider />

        <section class="section">
          <div class="section__head"><h2>外观</h2></div>
          <div class="theme-list">
            <button
              v-for="item in theme.themes"
              :key="item.id"
              type="button"
              class="theme-option"
              :class="{ 'theme-option--active': form.theme === item.id }"
              @click="chooseTheme(item.id)"
            >
              <span class="theme-option__name">{{ item.name }}</span>
              <span class="theme-option__desc">{{ item.desc }}</span>
            </button>
          </div>
        </section>

        <div class="actions">
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="settings.saving" @click="save">保存设置</el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import { musicOptions, type MusicId, type SystemSettings } from '../../api/settings'
import { useSettingsStore } from '../../stores/settings'
import { useThemeStore, type ThemeName } from '../../stores/theme'
import { useBackgroundMusic } from '../../composables/useBackgroundMusic'

const settings = useSettingsStore()
const theme = useThemeStore()
const {
  blocked: musicBlocked,
  play: playMusic,
  stop: stopMusic
} = useBackgroundMusic()

const form = reactive<SystemSettings>({ ...settings.settings, subjects: [...settings.settings.subjects] })

const normalizedSubjects = computed(() => {
  const unique = new Set<string>()
  for (const raw of form.subjects) {
    const subject = raw.trim()
    if (subject) unique.add(subject)
  }
  return [...unique]
})

function syncFromStore() {
  Object.assign(form, { ...settings.settings, subjects: [...settings.settings.subjects] })
}

function addSubject() {
  form.subjects.push('')
}

function removeSubject(index: number) {
  form.subjects.splice(index, 1)
  if (!normalizedSubjects.value.includes(form.defaultSubject)) {
    form.defaultSubject = normalizedSubjects.value[0] || ''
  }
}

function chooseTheme(id: ThemeName) {
  form.theme = id
  theme.setTheme(id)
}

function reset() {
  syncFromStore()
  theme.setTheme(form.theme)
}

async function save() {
  if (normalizedSubjects.value.length === 0) {
    ElMessage.error('至少保留一个科目')
    return
  }
  if (!normalizedSubjects.value.includes(form.defaultSubject)) {
    form.defaultSubject = normalizedSubjects.value[0]
  }
  const payload: SystemSettings = {
    subjects: normalizedSubjects.value,
    defaultSubject: form.defaultSubject,
    musicId: form.musicId as MusicId,
    musicEnabled: form.musicId !== 'none' && form.musicEnabled,
    defaultPomodoroMinutes: form.defaultPomodoroMinutes,
    theme: form.theme
  }
  await settings.save(payload)
  if (payload.musicEnabled) playMusic()
  else stopMusic()
}

watch(() => settings.settings, syncFromStore, { deep: true })
watch(() => form.musicId, (id) => {
  if (id === 'none') form.musicEnabled = false
})

onMounted(async () => {
  if (!settings.loaded) await settings.load()
  syncFromStore()
})
</script>

<style scoped>
.page { max-width: 920px; }
.section { margin: 0; }
.section__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}
.section__head h2 {
  margin: 0;
  font-size: var(--fs-lg);
}
.subject-list {
  display: grid;
  gap: 10px;
}
.subject-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 10px;
}
.unit {
  margin-left: 8px;
  color: var(--ink-faint);
}
.option-desc {
  float: right;
  color: var(--ink-faint);
  font-size: var(--fs-xs);
}
.theme-list {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 10px;
}
.theme-option {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
  color: var(--ink);
  cursor: pointer;
  text-align: left;
}
.theme-option--active {
  border-color: var(--cinnabar);
  box-shadow: 0 0 0 1px var(--cinnabar) inset;
}
.theme-option__name { font-weight: 600; }
.theme-option__desc {
  color: var(--ink-faint);
  font-size: var(--fs-xs);
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 22px;
}
@media (max-width: 720px) {
  .subject-row { grid-template-columns: 1fr; }
}
</style>
```

- [ ] **Step 4: Run frontend build**

Run:

```powershell
cd frontend
npm run build
```

Expected: TypeScript build succeeds.

- [ ] **Step 5: Commit**

```powershell
git add frontend/src/views/settings/SystemSettingsView.vue frontend/src/router/index.ts frontend/src/layouts/MainLayout.vue
git commit -m "feat(settings): add settings page"
```

---

### Task 6: Subject Defaults In Plan, Pomodoro, And Wrong Questions

**Files:**
- Modify: `frontend/src/views/plan/PlanListView.vue`
- Modify: `frontend/src/views/study/PomodoroView.vue`
- Modify: `frontend/src/views/wrong/WrongQuestionView.vue`

- [ ] **Step 1: Wire plan subject select**

Modify `PlanListView.vue` imports:

```ts
import { ref, reactive, onMounted } from 'vue'
import { useSettingsStore } from '../../stores/settings'
```

Add:

```ts
const settings = useSettingsStore()
```

Replace the filter subject input:

```vue
<el-select
  v-model="query.subject"
  clearable
  filterable
  allow-create
  placeholder="科目"
  style="width: 160px"
  @change="load"
>
  <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
</el-select>
```

Replace the dialog subject input:

```vue
<el-form-item label="科目" prop="subject">
  <el-select v-model="form.subject" filterable allow-create>
    <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
  </el-select>
</el-form-item>
```

Update `openCreate()`:

```ts
function openCreate() {
  editing.value = false
  editingId.value = null
  Object.assign(form, {
    title: '',
    subject: settings.defaultSubject || '',
    dailyTargetMinutes: 60,
    startDate: '',
    targetDate: '',
    remark: ''
  })
  dialogVisible.value = true
}
```

Update mounted hook:

```ts
onMounted(async () => {
  if (!settings.loaded) await settings.load()
  load()
})
```

- [ ] **Step 2: Wire pomodoro defaults**

Modify `PomodoroView.vue` imports:

```ts
import { reactive, onMounted } from 'vue'
import { useSettingsStore } from '../../stores/settings'
```

Add:

```ts
const settings = useSettingsStore()
```

Replace subject input:

```vue
<el-select v-model="startForm.subject" filterable allow-create placeholder="例如：数学">
  <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
</el-select>
```

Replace start form initialization:

```ts
const startForm = reactive({ subject: '', plannedMinutes: 25 })

onMounted(async () => {
  if (!settings.loaded) await settings.load()
  if (!startForm.subject) startForm.subject = settings.defaultSubject || ''
  startForm.plannedMinutes = settings.defaultPomodoroMinutes || 25
})
```

- [ ] **Step 3: Wire wrong question subject select**

Modify `WrongQuestionView.vue` imports:

```ts
import { ref, reactive, onMounted } from 'vue'
import { useSettingsStore } from '../../stores/settings'
```

Add:

```ts
const settings = useSettingsStore()
```

Replace filter input:

```vue
<el-select
  v-model="query.subject"
  clearable
  filterable
  allow-create
  style="width: 140px"
  @change="load"
>
  <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
</el-select>
```

Replace dialog subject input:

```vue
<el-form-item label="科目" prop="subject">
  <el-select v-model="form.subject" filterable allow-create>
    <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
  </el-select>
</el-form-item>
```

Update `resetForm()`:

```ts
function resetForm() {
  Object.assign(form, {
    subject: settings.defaultSubject || '',
    title: '',
    content: '',
    answer: '',
    analysis: '',
    difficulty: 'MEDIUM'
  })
  imageFile.value = null
  fileList.value = []
  if (editImageUrl.value) {
    URL.revokeObjectURL(editImageUrl.value)
    editImageUrl.value = ''
  }
}
```

Update mounted hook:

```ts
onMounted(async () => {
  if (!settings.loaded) await settings.load()
  load()
})
```

- [ ] **Step 4: Run frontend build**

Run:

```powershell
cd frontend
npm run build
```

Expected: build succeeds and no TypeScript errors remain.

- [ ] **Step 5: Commit**

```powershell
git add frontend/src/views/plan/PlanListView.vue frontend/src/views/study/PomodoroView.vue frontend/src/views/wrong/WrongQuestionView.vue
git commit -m "feat(settings): use subject preferences"
```

---

### Task 7: API And Design Documentation

**Files:**
- Modify: `docs/springboot-vue3-api.md`
- Modify: `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`
- Modify: `AGENTS.md`

- [ ] **Step 1: Update API document**

In `docs/springboot-vue3-api.md`, add to the implemented endpoint list:

```markdown
- `GET /api/settings`
- `PUT /api/settings`
```

Add a settings section:

````markdown
## 系统设置

### GET /api/settings

读取当前登录用户的系统设置。若用户还没有保存过设置，后端返回默认设置。

响应 `data`：

```json
{
  "subjects": ["数学", "英语", "政治", "专业课"],
  "defaultSubject": "数学",
  "musicId": "none",
  "musicEnabled": false,
  "defaultPomodoroMinutes": 25,
  "theme": "ink"
}
```

### PUT /api/settings

整体保存当前登录用户的系统设置。用户身份从 JWT 获取，前端不传 `userId`。

请求体：

```json
{
  "subjects": ["数学", "英语", "政治", "专业课"],
  "defaultSubject": "数学",
  "musicId": "rain",
  "musicEnabled": true,
  "defaultPomodoroMinutes": 45,
  "theme": "night"
}
```

校验规则：`subjects` 至少 1 项；单个科目最长 30；`defaultSubject` 必须在 `subjects` 中；`musicId` 为 `none/rain/lofi/library`；`theme` 为 `ink/night/grid/sakura`；`defaultPomodoroMinutes` 为 1-180。
````

- [ ] **Step 2: Update technical design document**

In `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`:

Add a feature subsection after personal profile:

```markdown
## 3.9 系统设置

| **功能** | **需求说明** | **关键规则** |
|----------|--------------|--------------|
| 学习科目 | 用户维护个人科目列表，供计划、番茄钟和错题表单选择。 | 允许临时手输科目；默认科目必须在科目列表中。 |
| 音乐设置 | 用户选择内置背景音乐，并可开启进入系统自动播放。 | 仅支持内置曲目，不支持上传和外链。 |
| 学习偏好 | 用户设置默认番茄钟时长。 | 时长范围 1-180 分钟。 |
| 外观设置 | 用户选择界面主题。 | 主题仍由前端 token 系统驱动。 |
```

Add route row:

```markdown
| 系统设置 | /settings | 科目、音乐、默认学习偏好和主题设置。 |
```

Add table row:

```markdown
| system_setting | 用户系统设置 | id, user_id, subjects_json, default_subject, music_id, music_enabled, default_pomodoro_minutes, theme, created_at, updated_at |
```

Add interface row:

```markdown
| 系统设置 | /api/settings |
```

- [ ] **Step 3: Update AGENTS.md project memory**

In `AGENTS.md`, add `system_setting` to the database table list:

```markdown
| `system_setting` | 个人系统设置（科目、音乐、默认偏好、主题） |
```

Add a settings risk rule:

```markdown
- 系统设置按 `system_setting.user_id` 与当前 JWT 用户绑定；前端不传 `userId`。科目列表至少一项，默认科目必须属于科目列表；音乐只允许 `none/rain/lofi/library`；主题只允许 `ink/night/grid/sakura`。
```

- [ ] **Step 4: Commit**

```powershell
git add docs/springboot-vue3-api.md docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md AGENTS.md
git commit -m "docs(settings): document system settings"
```

---

### Task 8: End-To-End Verification And Cleanup

**Files:**
- Verify all files changed by Tasks 1-7.

- [ ] **Step 1: Run backend tests**

Run:

```powershell
cd backend
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn test
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 2: Run frontend build**

Run:

```powershell
cd frontend
npm run build
```

Expected: `vue-tsc --noEmit && vite build` succeeds.

- [ ] **Step 3: Start backend**

Run in one terminal:

```powershell
cd backend
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn spring-boot:run
```

Expected: backend starts on `http://localhost:8081`.

- [ ] **Step 4: Start frontend**

Run in another terminal:

```powershell
cd frontend
npm run dev
```

Expected: Vite starts on `http://localhost:5173`.

- [ ] **Step 5: Manually verify settings flow**

Use `student1 / Student12345`:

1. Open `http://localhost:5173`.
2. Log in.
3. Open “系统设置” from the side navigation.
4. Add subject `线性代数`, set default subject to `线性代数`, set default pomodoro minutes to `35`, choose theme `night`, choose music `rain`, enable entering system playback, save.
5. Refresh the page.
6. Confirm theme remains `night`.
7. Open “学习计划” and click “新建计划”; confirm subject defaults to `线性代数` and subject dropdown includes `线性代数`.
8. Open “番茄钟”; confirm subject defaults to `线性代数` and duration defaults to `35`.
9. Open “错题本” and click “添加错题”; confirm subject defaults to `线性代数`.
10. If browser blocks auto-play, confirm the top-right earphone button appears and starts audio after click.

- [ ] **Step 6: Inspect git status**

Run:

```powershell
git status --short
```

Expected: only intentional source/doc/audio files are modified. Do not stage `backend/app.log.out`, `frontend/dev.log.out`, or `frontend/dev.log.err`.

- [ ] **Step 7: Final commit if verification required small fixes**

If Step 1-6 required follow-up source fixes, commit only those fixed files:

```powershell
git add <verified-source-files>
git commit -m "fix(settings): complete settings verification"
```

If Step 1-6 required no source fixes, skip this commit.
