# AI 助手 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** 引入 Spring AI，新增统一 AI 助手、管理员 AI 配置、AI 对话历史、AI 生成计划草稿和图片识别错题草稿。

**Architecture:** 后端新增 `com.yantu.ai` 垂直模块，管理员配置全站模型服务，普通用户和管理员共用同一个 AI 助手入口。AI 回复保存为会话消息，结构化计划/错题草稿通过确认卡片复用现有 `PlanService` 和 `WrongQuestionService` 保存。

**Tech Stack:** Spring Boot 3.3.2, Spring AI 1.x OpenAI starter, MyBatis-Plus, MySQL 8, Vue 3.4, Vite 5, TypeScript, Pinia, Element Plus.

---

## File Structure

Backend files:

- Modify `backend/pom.xml`: add Spring AI BOM and OpenAI starter.
- Modify `backend/src/main/resources/application.yml`: add `yantu.ai.config-key` environment-backed encryption key setting.
- Modify `backend/src/main/resources/db/schema.sql`: add AI tables and AI columns.
- Modify `backend/src/main/java/com/yantu/settings/entity/SystemSetting.java`: add `aiWrongQuestionSaveMode`.
- Modify `backend/src/main/java/com/yantu/settings/dto/SystemSettingRequest.java`: add AI preference field.
- Modify `backend/src/main/java/com/yantu/settings/vo/SystemSettingResponse.java`: return AI preference.
- Modify `backend/src/main/java/com/yantu/settings/service/SystemSettingService.java`: default and validate AI preference.
- Modify `backend/src/main/java/com/yantu/wrong/service/WrongQuestionService.java`: add AI image reuse creation method.
- Create `backend/src/main/java/com/yantu/ai/entity/AiConfig.java`: maps `ai_config`.
- Create `backend/src/main/java/com/yantu/ai/entity/AiConversation.java`: maps `ai_conversation`.
- Create `backend/src/main/java/com/yantu/ai/entity/AiMessage.java`: maps `ai_message`.
- Create `backend/src/main/java/com/yantu/ai/mapper/AiConfigMapper.java`.
- Create `backend/src/main/java/com/yantu/ai/mapper/AiConversationMapper.java`.
- Create `backend/src/main/java/com/yantu/ai/mapper/AiMessageMapper.java`.
- Create `backend/src/main/java/com/yantu/ai/dto/AiConfigRequest.java`.
- Create `backend/src/main/java/com/yantu/ai/dto/AiMessageRequest.java`.
- Create `backend/src/main/java/com/yantu/ai/dto/AiPlanDraftSaveRequest.java`.
- Create `backend/src/main/java/com/yantu/ai/dto/AiWrongQuestionDraftSaveRequest.java`.
- Create `backend/src/main/java/com/yantu/ai/vo/AiConfigResponse.java`.
- Create `backend/src/main/java/com/yantu/ai/vo/AiConversationResponse.java`.
- Create `backend/src/main/java/com/yantu/ai/vo/AiMessageResponse.java`.
- Create `backend/src/main/java/com/yantu/ai/vo/AiAssistantResponse.java`.
- Create `backend/src/main/java/com/yantu/ai/vo/AiStructuredCard.java`.
- Create `backend/src/main/java/com/yantu/ai/service/AiKeyCipher.java`: AES-GCM encrypt/decrypt for API Key.
- Create `backend/src/main/java/com/yantu/ai/service/AiConfigService.java`: admin config persistence and masking.
- Create `backend/src/main/java/com/yantu/ai/service/AiConversationService.java`: user-owned conversation/message persistence.
- Create `backend/src/main/java/com/yantu/ai/service/AiModelClient.java`: small internal interface for model calls.
- Create `backend/src/main/java/com/yantu/ai/service/SpringAiModelClient.java`: Spring AI OpenAI-compatible implementation.
- Create `backend/src/main/java/com/yantu/ai/service/AiStructuredOutputParser.java`: parse JSON blocks into structured cards.
- Create `backend/src/main/java/com/yantu/ai/service/AiAssistantService.java`: orchestration.
- Create `backend/src/main/java/com/yantu/ai/controller/AiAssistantController.java`.
- Create `backend/src/main/java/com/yantu/ai/controller/AdminAiConfigController.java`.
- Test `backend/src/test/java/com/yantu/ai/service/AiKeyCipherTest.java`.
- Test `backend/src/test/java/com/yantu/ai/service/AiConfigServiceTest.java`.
- Test `backend/src/test/java/com/yantu/ai/service/AiConversationServiceTest.java`.
- Test `backend/src/test/java/com/yantu/ai/service/AiStructuredOutputParserTest.java`.
- Test `backend/src/test/java/com/yantu/ai/service/AiAssistantServiceTest.java`.
- Modify tests `backend/src/test/java/com/yantu/settings/service/SystemSettingServiceTest.java`.
- Modify tests `backend/src/test/java/com/yantu/wrong/service/WrongQuestionServiceTest.java`.

Frontend files:

- Create `frontend/src/api/ai.ts`: AI assistant and admin config API functions.
- Create `frontend/src/views/ai/AiAssistantView.vue`: single conversational AI assistant.
- Create `frontend/src/views/admin/AdminAiConfigView.vue`: admin AI config page.
- Modify `frontend/src/router/index.ts`: add `/ai-assistant` and `/admin/ai-config`.
- Modify `frontend/src/layouts/MainLayout.vue`: add AI Assistant menu item and admin AI Config menu item.
- Modify `frontend/src/api/settings.ts`: add `aiWrongQuestionSaveMode`.
- Modify `frontend/src/stores/settings.ts`: persist new AI preference.
- Modify `frontend/src/views/settings/SystemSettingsView.vue`: user AI wrong-question save mode control.

Docs:

- Modify `docs/springboot-vue3-api.md`: document AI APIs and changed settings/wrong question fields.
- Modify `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`: document AI assistant and admin config.
- Modify `AGENTS.md` only if new durable project rules are needed; otherwise leave it untouched.

---

## Task 1: Spring AI Dependency And Database Shape

**Files:**
- Modify: `backend/pom.xml`
- Modify: `backend/src/main/resources/application.yml`
- Modify: `backend/src/main/resources/db/schema.sql`
- Test: `mvn -f backend/pom.xml test`

- [x] **Step 1: Add Spring AI dependency management and OpenAI starter**

In `backend/pom.xml`, add the property:

```xml
<spring-ai.version>1.0.9</spring-ai.version>
```

Add dependency management after `</properties>`:

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-bom</artifactId>
            <version>${spring-ai.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

Add this dependency:

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-openai</artifactId>
</dependency>
```

- [x] **Step 2: Add non-secret AI encryption setting**

In `backend/src/main/resources/application.yml`, add under existing `yantu:` settings:

```yaml
yantu:
  ai:
    config-key: ${YANTU_AI_CONFIG_KEY:}
```

If the file already has a `yantu:` block, merge this into it instead of creating a duplicate root.

- [x] **Step 3: Extend schema**

In `backend/src/main/resources/db/schema.sql`, add `ai_wrong_question_save_mode` to `system_setting`:

```sql
  ai_wrong_question_save_mode VARCHAR(30) NOT NULL DEFAULT 'DRAFT_CONFIRM',
```

Add this constraint in `system_setting`:

```sql
  CONSTRAINT ck_system_setting_ai_wrong_mode CHECK (ai_wrong_question_save_mode IN ('DRAFT_CONFIRM','AUTO_SAVE'))
```

Add new tables after `system_setting`:

```sql
CREATE TABLE ai_config (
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

CREATE TABLE ai_conversation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_ai_conversation_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  KEY idx_ai_conversation_user_time (user_id, updated_at)
) ENGINE=InnoDB;

CREATE TABLE ai_message (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  conversation_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  role VARCHAR(20) NOT NULL,
  content TEXT NULL,
  attachment_type VARCHAR(30) NULL,
  attachment_path VARCHAR(255) NULL,
  structured_type VARCHAR(40) NOT NULL DEFAULT 'NONE',
  structured_payload JSON NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_ai_message_conversation FOREIGN KEY (conversation_id) REFERENCES ai_conversation(id) ON DELETE CASCADE,
  CONSTRAINT fk_ai_message_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT ck_ai_message_role CHECK (role IN ('USER','ASSISTANT','SYSTEM')),
  CONSTRAINT ck_ai_message_structured_type CHECK (structured_type IN ('NONE','PLAN_DRAFT','WRONG_QUESTION_DRAFT')),
  KEY idx_ai_message_conversation_time (conversation_id, created_at),
  KEY idx_ai_message_user_time (user_id, created_at)
) ENGINE=InnoDB;
```

- [x] **Step 4: Run dependency and test verification**

Run:

```powershell
mvn -f backend/pom.xml test
```

Expected: build succeeds. If dependency resolution fails because Spring AI `1.0.9` conflicts with Spring Boot `3.3.2`, stop and update this plan before implementation; do not silently upgrade Spring Boot because `AGENTS.md` requires Spring Boot `3.3.2`.

- [x] **Step 5: Commit**

```powershell
git add backend/pom.xml backend/src/main/resources/application.yml backend/src/main/resources/db/schema.sql
git commit -m "feat(ai): add spring ai schema foundation"
```

---

## Task 2: User AI Preference And AI Wrong Question Helper

**Files:**
- Modify: `backend/src/main/java/com/yantu/settings/entity/SystemSetting.java`
- Modify: `backend/src/main/java/com/yantu/settings/dto/SystemSettingRequest.java`
- Modify: `backend/src/main/java/com/yantu/settings/vo/SystemSettingResponse.java`
- Modify: `backend/src/main/java/com/yantu/settings/service/SystemSettingService.java`
- Modify: `backend/src/main/java/com/yantu/wrong/service/WrongQuestionService.java`
- Test: `backend/src/test/java/com/yantu/settings/service/SystemSettingServiceTest.java`
- Test: `backend/src/test/java/com/yantu/wrong/service/WrongQuestionServiceTest.java`

- [x] **Step 1: Write failing system setting tests**

Add tests in `SystemSettingServiceTest`:

```java
@Test
void defaultsAiWrongQuestionSaveModeToDraftConfirm() {
    SystemSettingResponse response = service.get(1L);

    assertThat(response.aiWrongQuestionSaveMode()).isEqualTo("DRAFT_CONFIRM");
}

@Test
void rejectsUnknownAiWrongQuestionSaveMode() {
    SystemSettingRequest request = new SystemSettingRequest(
            List.of("数学"),
            "数学",
            "none",
            false,
            25,
            "ink",
            "DIRECT_WRITE"
    );

    assertThatThrownBy(() -> service.save(1L, request))
            .isInstanceOf(BusinessException.class)
            .hasMessage("AI错题保存模式不存在");
}
```

- [x] **Step 2: Run setting tests red**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=SystemSettingServiceTest test
```

Expected: compilation fails because `aiWrongQuestionSaveMode` is not yet in request/response.

- [x] **Step 3: Implement setting field**

Add `aiWrongQuestionSaveMode` to `SystemSetting`, `SystemSettingRequest`, and `SystemSettingResponse`.

In `SystemSettingService`, add:

```java
private static final Set<String> AI_WRONG_MODES = Set.of("DRAFT_CONFIRM", "AUTO_SAVE");
```

Update defaults:

```java
return new SystemSettingResponse(DEFAULT_SUBJECTS, "数学", "none", false, 25, "ink", "DRAFT_CONFIRM");
```

Validate in `normalize`:

```java
String aiWrongMode = StringUtils.hasText(request.aiWrongQuestionSaveMode())
        ? request.aiWrongQuestionSaveMode()
        : "DRAFT_CONFIRM";
if (!AI_WRONG_MODES.contains(aiWrongMode)) {
    throw new BusinessException(HttpStatus.BAD_REQUEST, "AI错题保存模式不存在");
}
```

Extend `Normalized` with `String aiWrongQuestionSaveMode`, set it in `fill`, and return it from `save`/`toResponse`.

- [x] **Step 4: Write failing AI wrong question helper test**

Add tests in `WrongQuestionServiceTest`:

```java
@Test
void createFromAiReusesExistingImageUrl() {
    WrongQuestionRequest request = new WrongQuestionRequest(
            "数学", "AI识别题", "题干", "答案", "解析", "HARD");

    WrongQuestionResponse response = service.createFromAi(
            1L, request, "ai-images/2026/06/question.png");

    assertThat(response.imageUrl()).isEqualTo("ai-images/2026/06/question.png");
}
```

- [x] **Step 5: Run wrong question tests red**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=WrongQuestionServiceTest test
```

Expected: compilation fails because `createFromAi` is missing.

- [x] **Step 6: Implement AI wrong question helper**

Add:

```java
@Transactional
public WrongQuestionResponse createFromAi(Long userId, WrongQuestionRequest request, String existingImageUrl) {
    validateContent(request, null, existingImageUrl);
    WrongQuestion question = new WrongQuestion();
    question.setUserId(userId);
    fill(question, request);
    question.setMasteryStatus("UNREVIEWED");
    question.setImageUrl(existingImageUrl);
    LocalDateTime now = LocalDateTime.now();
    question.setCreatedAt(now);
    question.setUpdatedAt(now);
    wrongQuestionMapper.insert(question);
    return toResponse(question);
}
```

- [x] **Step 7: Run focused tests green**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=SystemSettingServiceTest,WrongQuestionServiceTest test
```

Expected: all selected tests pass.

- [x] **Step 8: Commit**

```powershell
git add backend/src/main/java/com/yantu/settings backend/src/main/java/com/yantu/wrong backend/src/test/java/com/yantu/settings/service/SystemSettingServiceTest.java backend/src/test/java/com/yantu/wrong/service/WrongQuestionServiceTest.java
git commit -m "feat(ai): add user ai preferences"
```

---

## Task 3: Admin AI Config Backend

**Files:**
- Create: `backend/src/main/java/com/yantu/ai/entity/AiConfig.java`
- Create: `backend/src/main/java/com/yantu/ai/mapper/AiConfigMapper.java`
- Create: `backend/src/main/java/com/yantu/ai/dto/AiConfigRequest.java`
- Create: `backend/src/main/java/com/yantu/ai/vo/AiConfigResponse.java`
- Create: `backend/src/main/java/com/yantu/ai/service/AiKeyCipher.java`
- Create: `backend/src/main/java/com/yantu/ai/service/AiConfigService.java`
- Create: `backend/src/main/java/com/yantu/ai/controller/AdminAiConfigController.java`
- Test: `backend/src/test/java/com/yantu/ai/service/AiKeyCipherTest.java`
- Test: `backend/src/test/java/com/yantu/ai/service/AiConfigServiceTest.java`

- [x] **Step 1: Write failing cipher tests**

Create `AiKeyCipherTest`:

```java
package com.yantu.ai.service;

import com.yantu.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiKeyCipherTest {
    @Test
    void encryptsAndDecryptsApiKey() {
        AiKeyCipher cipher = new AiKeyCipher("0123456789abcdef0123456789abcdef");

        String encrypted = cipher.encrypt("sk-test-1234");

        assertThat(encrypted).isNotEqualTo("sk-test-1234");
        assertThat(cipher.decrypt(encrypted)).isEqualTo("sk-test-1234");
    }

    @Test
    void rejectsEncryptionWithoutConfiguredKey() {
        AiKeyCipher cipher = new AiKeyCipher("");

        assertThatThrownBy(() -> cipher.encrypt("sk-test"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("AI配置密钥未设置");
    }
}
```

- [x] **Step 2: Implement `AiKeyCipher`**

Use AES-GCM with a 12-byte IV and Base64 payload:

```java
public String encrypt(String plainText) {
    if (!StringUtils.hasText(configKey)) {
        throw new BusinessException(HttpStatus.BAD_REQUEST, "AI配置密钥未设置");
    }
    byte[] iv = new byte[12];
    new SecureRandom().nextBytes(iv);
    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
    cipher.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(128, iv));
    byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
    byte[] payload = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
    return Base64.getEncoder().encodeToString(payload);
}
```

`key()` must require exactly 32 UTF-8 bytes so the environment value is predictable:

```java
private SecretKeySpec key() {
    byte[] bytes = configKey.getBytes(StandardCharsets.UTF_8);
    if (bytes.length != 32) {
        throw new BusinessException(HttpStatus.BAD_REQUEST, "AI配置密钥长度必须为32字节");
    }
    return new SecretKeySpec(bytes, "AES");
}
```

- [x] **Step 3: Write failing config service tests**

Create `AiConfigServiceTest` with MyBatis mapper mocks:

```java
@Test
void savesConfigWithEncryptedKeyAndMaskedKey() {
    AiConfigMapper mapper = mock(AiConfigMapper.class);
    AiConfigService service = new AiConfigService(mapper, new AiKeyCipher("0123456789abcdef0123456789abcdef"));
    AiConfigRequest request = new AiConfigRequest(true, "OPENAI_COMPATIBLE",
            "https://api.example.com", "sk-test-abcdef", "gpt-4.1-mini", "gpt-4.1-mini", 60, 5);

    AiConfigResponse response = service.save(99L, request);

    ArgumentCaptor<AiConfig> captor = ArgumentCaptor.forClass(AiConfig.class);
    verify(mapper).insert(captor.capture());
    assertThat(captor.getValue().getApiKeyCipher()).isNotEqualTo("sk-test-abcdef");
    assertThat(response.apiKeyMask()).isEqualTo("sk-****cdef");
}

@Test
void returnsMaskedConfigOnly() {
    AiConfig config = new AiConfig();
    config.setId(1L);
    config.setEnabled(true);
    config.setProvider("OPENAI_COMPATIBLE");
    config.setBaseUrl("https://api.example.com");
    config.setApiKeyMask("sk-****cdef");
    config.setTextModel("gpt-4.1-mini");
    config.setVisionModel("gpt-4.1-mini");
    config.setTimeoutSeconds(60);
    config.setMaxImageSizeMb(5);
    AiConfigMapper mapper = mock(AiConfigMapper.class);
    when(mapper.selectList(any())).thenReturn(List.of(config));

    AiConfigResponse response = new AiConfigService(mapper, new AiKeyCipher("0123456789abcdef0123456789abcdef")).get();

    assertThat(response.apiKeyMask()).isEqualTo("sk-****cdef");
}
```

- [x] **Step 4: Implement config entity, mapper, DTO, VO, and service**

Use `@TableName("ai_config")` on `AiConfig`. Fields match `schema.sql`.

`AiConfigRequest`:

```java
public record AiConfigRequest(Boolean enabled, String provider, String baseUrl, String apiKey,
                              String textModel, String visionModel, Integer timeoutSeconds,
                              Integer maxImageSizeMb) {
}
```

`AiConfigResponse`:

```java
public record AiConfigResponse(Boolean enabled, String provider, String baseUrl, String apiKeyMask,
                               String textModel, String visionModel, Integer timeoutSeconds,
                               Integer maxImageSizeMb) {
}
```

`AiConfigService.save` validates:

- provider must be `OPENAI_COMPATIBLE`.
- enabled config requires nonblank `baseUrl`, `apiKey` or existing encrypted key, `textModel`, and `visionModel`.
- timeout defaults to 60 and must be 5-180.
- max image size defaults to 5 and must be 1-20.

- [x] **Step 4.1: Add runtime config helpers**

Add:

```java
public AiConfig requireEnabled() {
    AiConfig config = currentConfig();
    if (config == null || !Boolean.TRUE.equals(config.getEnabled())) {
        throw new BusinessException(HttpStatus.BAD_REQUEST, "AI暂不可用");
    }
    if (!StringUtils.hasText(config.getBaseUrl())
            || !StringUtils.hasText(config.getApiKeyCipher())
            || !StringUtils.hasText(config.getTextModel())
            || !StringUtils.hasText(config.getVisionModel())) {
        throw new BusinessException(HttpStatus.BAD_REQUEST, "AI配置不完整");
    }
    return config;
}
```

Add `String apiKey(AiConfig config)` that decrypts `config.getApiKeyCipher()` through `AiKeyCipher`.

- [x] **Step 5: Implement admin controller**

Create `AdminAiConfigController`:

```java
@RestController
@RequestMapping("/api/admin/ai-config")
public class AdminAiConfigController {
    private final AiConfigService service;

    public AdminAiConfigController(AiConfigService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<AiConfigResponse> get() {
        return ApiResponse.success(service.get());
    }

    @PutMapping
    public ApiResponse<AiConfigResponse> save(@AuthenticationPrincipal LoginUser user,
                                              @Valid @RequestBody AiConfigRequest request) {
        return ApiResponse.success(service.save(user.id(), request));
    }

    @PostMapping("/test")
    public ApiResponse<Boolean> test() {
        return ApiResponse.success(service.testCurrentConfig());
    }
}
```

The existing security config protects `/api/admin/**` for admins; if it does not, add `requiresAdmin` enforcement in Spring Security before this commit.

`AiConfigService.testCurrentConfig()` calls `requireEnabled()` first and delegates to `AiModelClient.test(config)`. Wire this by injecting `ObjectProvider<AiModelClient>` into `AiConfigService`, or keep test implementation in `AdminAiConfigController` by injecting both `AiConfigService` and `AiModelClient`. Use the latter if it avoids a circular dependency.

- [x] **Step 6: Run tests**

Run:

```powershell
mvn -f backend/pom.xml -Dtest=AiKeyCipherTest,AiConfigServiceTest test
mvn -f backend/pom.xml test
```

Expected: focused tests and full backend suite pass.

- [x] **Step 7: Commit**

```powershell
git add backend/src/main/java/com/yantu/ai backend/src/test/java/com/yantu/ai
git commit -m "feat(ai): add admin model configuration"
```

---

## Task 4: AI Conversation Persistence Backend

**Files:**
- Create: `backend/src/main/java/com/yantu/ai/entity/AiConversation.java`
- Create: `backend/src/main/java/com/yantu/ai/entity/AiMessage.java`
- Create: `backend/src/main/java/com/yantu/ai/mapper/AiConversationMapper.java`
- Create: `backend/src/main/java/com/yantu/ai/mapper/AiMessageMapper.java`
- Create: `backend/src/main/java/com/yantu/ai/vo/AiConversationResponse.java`
- Create: `backend/src/main/java/com/yantu/ai/vo/AiMessageResponse.java`
- Create: `backend/src/main/java/com/yantu/ai/service/AiConversationService.java`
- Test: `backend/src/test/java/com/yantu/ai/service/AiConversationServiceTest.java`

- [x] **Step 1: Write failing conversation tests**

Create tests:

```java
@Test
void createsConversationForCurrentUser() {
    AiConversationMapper conversationMapper = mock(AiConversationMapper.class);
    AiMessageMapper messageMapper = mock(AiMessageMapper.class);
    AiConversationService service = new AiConversationService(conversationMapper, messageMapper);

    AiConversationResponse response = service.create(7L, "数学计划");

    ArgumentCaptor<AiConversation> captor = ArgumentCaptor.forClass(AiConversation.class);
    verify(conversationMapper).insert(captor.capture());
    assertThat(captor.getValue().getUserId()).isEqualTo(7L);
    assertThat(captor.getValue().getTitle()).isEqualTo("数学计划");
}

@Test
void rejectsMessagesForOtherUsersConversation() {
    AiConversationMapper conversationMapper = mock(AiConversationMapper.class);
    AiMessageMapper messageMapper = mock(AiMessageMapper.class);
    when(conversationMapper.selectOne(any())).thenReturn(null);

    AiConversationService service = new AiConversationService(conversationMapper, messageMapper);

    assertThatThrownBy(() -> service.messages(7L, 99L))
            .isInstanceOf(BusinessException.class)
            .hasMessage("AI会话不存在");
}
```

- [x] **Step 2: Implement entities, mappers, service**

`AiConversationService` methods:

```java
public List<AiConversationResponse> list(Long userId)
public AiConversationResponse create(Long userId, String title)
public List<AiMessageResponse> messages(Long userId, Long conversationId)
public AiMessage saveUserMessage(Long userId, Long conversationId, String content, String attachmentType, String attachmentPath)
public AiMessage saveAssistantMessage(Long userId, Long conversationId, String content, String structuredType, String structuredPayload)
public AiMessage requireOwnedMessage(Long userId, Long conversationId, Long messageId)
```

Every query must filter by `user_id`.

- [x] **Step 3: Run focused tests**

```powershell
mvn -f backend/pom.xml -Dtest=AiConversationServiceTest test
```

Expected: pass.

- [x] **Step 4: Commit**

```powershell
git add backend/src/main/java/com/yantu/ai/entity backend/src/main/java/com/yantu/ai/mapper backend/src/main/java/com/yantu/ai/vo backend/src/main/java/com/yantu/ai/service/AiConversationService.java backend/src/test/java/com/yantu/ai/service/AiConversationServiceTest.java
git commit -m "feat(ai): persist assistant conversations"
```

---

## Task 5: AI Structured Output And Model Client

**Files:**
- Create: `backend/src/main/java/com/yantu/ai/service/AiModelClient.java`
- Create: `backend/src/main/java/com/yantu/ai/service/SpringAiModelClient.java`
- Create: `backend/src/main/java/com/yantu/ai/service/AiStructuredOutputParser.java`
- Create: `backend/src/main/java/com/yantu/ai/vo/AiStructuredCard.java`
- Test: `backend/src/test/java/com/yantu/ai/service/AiStructuredOutputParserTest.java`

- [x] **Step 1: Write parser tests**

Create tests:

```java
@Test
void parsesPlanDraftJsonBlock() {
    AiStructuredOutputParser parser = new AiStructuredOutputParser(new ObjectMapper());
    String text = """
            建议如下。
            ```json
            {"type":"PLAN_DRAFT","advice":"数学优先","plans":[{"title":"数学强化","subject":"数学","dailyTargetMinutes":90,"remark":"高数"}]}
            ```
            """;

    List<AiStructuredCard> cards = parser.parse(text);

    assertThat(cards).hasSize(1);
    assertThat(cards.get(0).type()).isEqualTo("PLAN_DRAFT");
}

@Test
void returnsEmptyCardsForInvalidJson() {
    AiStructuredOutputParser parser = new AiStructuredOutputParser(new ObjectMapper());

    assertThat(parser.parse("普通回复")).isEmpty();
}
```

- [x] **Step 2: Implement parser**

`AiStructuredOutputParser.parse(String text)`:

- Find fenced ` ```json ... ``` ` blocks first.
- If none, try first substring from `{` to last `}`.
- Parse with Jackson.
- Accept `type` values `PLAN_DRAFT` and `WRONG_QUESTION_DRAFT`.
- Return `List<AiStructuredCard>`.

`AiStructuredCard`:

```java
public record AiStructuredCard(String type, JsonNode payload, List<String> missingFields) {
}
```

- [x] **Step 3: Define model client interface**

Create:

```java
public interface AiModelClient {
    String chat(AiConfig config, List<AiMessage> history, String userText, Path imagePath);
    boolean test(AiConfig config);
}
```

`SpringAiModelClient` uses Spring AI OpenAI-compatible classes. The implementation builds a model client from database config per call. It must pass only user content, safe system prompt, and optional image bytes to the model.

- [x] **Step 4: Run parser tests**

```powershell
mvn -f backend/pom.xml -Dtest=AiStructuredOutputParserTest test
```

Expected: pass.

- [x] **Step 5: Commit**

```powershell
git add backend/src/main/java/com/yantu/ai/service/AiModelClient.java backend/src/main/java/com/yantu/ai/service/SpringAiModelClient.java backend/src/main/java/com/yantu/ai/service/AiStructuredOutputParser.java backend/src/main/java/com/yantu/ai/vo/AiStructuredCard.java backend/src/test/java/com/yantu/ai/service/AiStructuredOutputParserTest.java
git commit -m "feat(ai): add model client and output parsing"
```

---

## Task 6: AI Assistant Backend Workflow

**Files:**
- Create: `backend/src/main/java/com/yantu/ai/dto/AiMessageRequest.java`
- Create: `backend/src/main/java/com/yantu/ai/dto/AiPlanDraftSaveRequest.java`
- Create: `backend/src/main/java/com/yantu/ai/dto/AiWrongQuestionDraftSaveRequest.java`
- Create: `backend/src/main/java/com/yantu/ai/vo/AiAssistantResponse.java`
- Create: `backend/src/main/java/com/yantu/ai/service/AiAssistantService.java`
- Create: `backend/src/main/java/com/yantu/ai/controller/AiAssistantController.java`
- Test: `backend/src/test/java/com/yantu/ai/service/AiAssistantServiceTest.java`

- [x] **Step 1: Write assistant service tests**

Add tests:

```java
@Test
void returnsBusinessErrorWhenAiDisabled() {
    AiConfigService configService = mock(AiConfigService.class);
    when(configService.requireEnabled()).thenThrow(new BusinessException(HttpStatus.BAD_REQUEST, "AI暂不可用"));

    AiAssistantService service = new AiAssistantService(configService, conversationService, modelClient,
            parser, planService, wrongQuestionService, systemSettingService, "D:/tmp/uploads");

    assertThatThrownBy(() -> service.send(1L, 10L, "帮我制定计划", null))
            .isInstanceOf(BusinessException.class)
            .hasMessage("AI暂不可用");
}

@Test
void savesAssistantMessageWithStructuredPlanCard() {
    when(modelClient.chat(any(), anyList(), anyString(), isNull())).thenReturn("""
            好的。
            ```json
            {"type":"PLAN_DRAFT","advice":"数学优先","plans":[{"title":"数学强化","subject":"数学","dailyTargetMinutes":90,"remark":"高数"}]}
            ```
            """);

    AiAssistantResponse response = service.send(1L, 10L, "帮我制定计划", null);

    assertThat(response.structuredCards()).extracting(AiStructuredCard::type).contains("PLAN_DRAFT");
}
```

- [x] **Step 2: Implement assistant send flow**

`AiAssistantService.send(Long userId, Long conversationId, String content, MultipartFile image)`:

1. `AiConfig config = configService.requireEnabled()`.
2. Store image under `uploads/ai-images/yyyy/MM/{uuid}.{ext}` if provided.
3. Save user message.
4. Load current conversation messages.
5. Call `modelClient.chat(config, history, content, imagePath)`.
6. Parse structured cards.
7. Save assistant message with `structured_type` and JSON payload if one card exists, otherwise `NONE`.
8. If card is `WRONG_QUESTION_DRAFT` and current `SystemSettingResponse.aiWrongQuestionSaveMode()` is `AUTO_SAVE`, validate required fields and call `wrongQuestionService.createFromAi`.
9. Return `AiAssistantResponse`.

Allowed image extensions: `jpg`, `jpeg`, `png`, `webp`. Oversized images must compare `image.getSize()` against `config.maxImageSizeMb()`.

- [x] **Step 3: Implement save plan draft**

`AiAssistantService.savePlanDraft(Long userId, AiPlanDraftSaveRequest request)`:

- Verify `assistantMessageId` belongs to `conversationId` and `userId`.
- For each edited plan, call:

```java
planService.create(userId, new PlanRequest(title, subject, dailyTargetMinutes, remark));
```

- Return saved `PlanResponse` list.

- [x] **Step 4: Implement save wrong question draft**

`AiAssistantService.saveWrongQuestionDraft(Long userId, AiWrongQuestionDraftSaveRequest request)`:

- Verify `assistantMessageId` belongs to `conversationId` and `userId`.
- Use the source user image attachment from the same conversation when present.
- Call:

```java
wrongQuestionService.createFromAi(userId, new WrongQuestionRequest(subject, title, content, answer, analysis, difficulty), imageUrl);
```

- [x] **Step 5: Implement controller**

Routes:

```java
GET /api/ai/conversations
POST /api/ai/conversations
GET /api/ai/conversations/{id}/messages
POST /api/ai/conversations/{id}/messages
POST /api/ai/plan-drafts/save
POST /api/ai/wrong-question-drafts/save
```

Use `@AuthenticationPrincipal LoginUser user` in every method and pass `user.id()`.

- [x] **Step 6: Run focused and full backend tests**

```powershell
mvn -f backend/pom.xml -Dtest=AiAssistantServiceTest test
mvn -f backend/pom.xml test
```

Expected: all pass.

- [x] **Step 7: Commit**

```powershell
git add backend/src/main/java/com/yantu/ai backend/src/test/java/com/yantu/ai/service/AiAssistantServiceTest.java
git commit -m "feat(ai): add assistant workflow"
```

---

## Task 7: Frontend API, Routes, And Settings Types

**Files:**
- Create: `frontend/src/api/ai.ts`
- Modify: `frontend/src/api/settings.ts`
- Modify: `frontend/src/stores/settings.ts`
- Modify: `frontend/src/router/index.ts`
- Modify: `frontend/src/layouts/MainLayout.vue`

- [x] **Step 1: Add AI API client**

Create `frontend/src/api/ai.ts`:

```ts
import { http, unwrap } from './http'

export interface AiConversation {
  id: number
  title: string
  createdAt: string
  updatedAt: string
}

export interface AiStructuredCard {
  type: 'PLAN_DRAFT' | 'WRONG_QUESTION_DRAFT'
  payload: unknown
  missingFields: string[]
}

export interface AiMessage {
  id: number
  role: 'USER' | 'ASSISTANT' | 'SYSTEM'
  content: string
  attachmentType?: string
  attachmentPath?: string
  structuredType: 'NONE' | 'PLAN_DRAFT' | 'WRONG_QUESTION_DRAFT'
  structuredPayload?: unknown
  createdAt: string
}

export interface AiAssistantResponse {
  assistantMessage: AiMessage
  structuredCards: AiStructuredCard[]
  autoSavedResults: unknown[]
}

export interface AiConfig {
  enabled: boolean
  provider: 'OPENAI_COMPATIBLE'
  baseUrl: string
  apiKeyMask?: string
  textModel: string
  visionModel: string
  timeoutSeconds: number
  maxImageSizeMb: number
}

export const listAiConversations = () => unwrap<AiConversation[]>(http.get('/ai/conversations'))
export const createAiConversation = (title?: string) => unwrap<AiConversation>(http.post('/ai/conversations', { title }))
export const listAiMessages = (id: number) => unwrap<AiMessage[]>(http.get(`/ai/conversations/${id}/messages`))

export function sendAiMessage(conversationId: number, content: string, image?: File) {
  const form = new FormData()
  form.append('content', content)
  if (image) form.append('image', image)
  return unwrap<AiAssistantResponse>(http.post(`/ai/conversations/${conversationId}/messages`, form))
}

export const saveAiPlanDraft = (payload: unknown) => unwrap(http.post('/ai/plan-drafts/save', payload))
export const saveAiWrongQuestionDraft = (payload: unknown) => unwrap(http.post('/ai/wrong-question-drafts/save', payload))
export const getAdminAiConfig = () => unwrap<AiConfig>(http.get('/admin/ai-config'))
export const saveAdminAiConfig = (payload: AiConfig & { apiKey?: string }) => unwrap<AiConfig>(http.put('/admin/ai-config', payload))
export const testAdminAiConfig = () => unwrap(http.post('/admin/ai-config/test'))
```

- [x] **Step 2: Add settings and wrong question types**

In `frontend/src/api/settings.ts`, add:

```ts
export type AiWrongQuestionSaveMode = 'DRAFT_CONFIRM' | 'AUTO_SAVE'
```

Add `aiWrongQuestionSaveMode: AiWrongQuestionSaveMode` to request/response types and default payloads.

- [x] **Step 3: Add routes**

In `frontend/src/router/index.ts`, add authenticated route:

```ts
{
  path: 'ai-assistant',
  name: 'ai-assistant',
  component: () => import('../views/ai/AiAssistantView.vue')
}
```

Add admin route:

```ts
{
  path: 'admin/ai-config',
  name: 'admin-ai-config',
  component: () => import('../views/admin/AdminAiConfigView.vue'),
  meta: { requiresAdmin: true }
}
```

- [x] **Step 4: Add navigation**

In `MainLayout.vue`, import an icon:

```ts
import { MagicStick } from '@element-plus/icons-vue'
```

Add menu item after dashboard:

```vue
<el-menu-item index="/ai-assistant"><el-icon><MagicStick /></el-icon><template #title>AI 助手</template></el-menu-item>
```

Add admin submenu item:

```vue
<el-menu-item index="/admin/ai-config">AI 配置</el-menu-item>
```

- [x] **Step 5: Build frontend**

```powershell
cd frontend
npm run build
```

Expected: TypeScript and Vite build pass.

- [x] **Step 6: Commit**

```powershell
git add frontend/src/api/ai.ts frontend/src/api/settings.ts frontend/src/stores/settings.ts frontend/src/api/wrongQuestions.ts frontend/src/router/index.ts frontend/src/layouts/MainLayout.vue
git commit -m "feat(ai): add frontend api and routes"
```

---

## Task 8: AI Assistant Page

**Files:**
- Create: `frontend/src/views/ai/AiAssistantView.vue`

- [x] **Step 1: Create assistant page component**

Implement a single-page conversational workspace with:

- left conversation list
- central message stream
- bottom text input
- image upload button
- structured card rendering

Use Element Plus components:

```vue
<el-upload :auto-upload="false" :show-file-list="false" accept=".jpg,.jpeg,.png,.webp" :on-change="onImageSelected">
  <el-button :icon="Paperclip" circle />
</el-upload>
<el-input v-model="draft" type="textarea" :rows="2" maxlength="1000" show-word-limit />
<el-button type="primary" :icon="Position" :loading="sending" @click="send">发送</el-button>
```

- [x] **Step 2: Add plan draft card**

Render `PLAN_DRAFT` payload as editable rows:

```vue
<el-form label-position="top">
  <el-form-item label="标题"><el-input v-model="plan.title" /></el-form-item>
  <el-form-item label="科目"><el-input v-model="plan.subject" /></el-form-item>
  <el-form-item label="每日目标分钟"><el-input-number v-model="plan.dailyTargetMinutes" :min="1" :max="1440" /></el-form-item>
  <el-form-item label="备注"><el-input v-model="plan.remark" type="textarea" /></el-form-item>
</el-form>
<el-button type="primary" @click="savePlanDraft(card)">保存计划</el-button>
```

- [x] **Step 3: Add wrong question draft card**

Render `WRONG_QUESTION_DRAFT` as editable fields:

```vue
<el-form label-position="top">
  <el-form-item label="科目"><el-input v-model="question.subject" /></el-form-item>
  <el-form-item label="标题"><el-input v-model="question.title" /></el-form-item>
  <el-form-item label="题干"><el-input v-model="question.content" type="textarea" /></el-form-item>
  <el-form-item label="答案"><el-input v-model="question.answer" type="textarea" /></el-form-item>
  <el-form-item label="解析"><el-input v-model="question.analysis" type="textarea" /></el-form-item>
  <el-form-item label="难度">
    <el-select v-model="question.difficulty">
      <el-option label="简单" value="EASY" />
      <el-option label="中等" value="MEDIUM" />
      <el-option label="困难" value="HARD" />
    </el-select>
  </el-form-item>
</el-form>
<el-button type="primary" @click="saveWrongQuestionDraft(card)">保存错题</el-button>
```

- [x] **Step 4: Add empty/error/loading states**

Required states:

- no conversations: show empty state and “新建会话”.
- AI not configured: show backend error message from `err.response.data.message`.
- sending: disable send button.
- image selected: show file name and clear button.

- [x] **Step 5: Build frontend**

```powershell
cd frontend
npm run build
```

Expected: pass.

- [x] **Step 6: Commit**

```powershell
git add frontend/src/views/ai/AiAssistantView.vue
git commit -m "feat(ai): add assistant page"
```

---

## Task 9: Admin AI Config Page And User Setting UI

**Files:**
- Create: `frontend/src/views/admin/AdminAiConfigView.vue`
- Modify: `frontend/src/views/settings/SystemSettingsView.vue`

- [x] **Step 1: Create admin config view**

Page structure:

```vue
<PageHeader title="AI 配置" subtitle="配置全站统一使用的模型服务" />
<el-form label-position="top" class="settings-form">
  <el-form-item label="启用 AI"><el-switch v-model="form.enabled" /></el-form-item>
  <el-form-item label="供应商"><el-select v-model="form.provider"><el-option label="OpenAI 兼容" value="OPENAI_COMPATIBLE" /></el-select></el-form-item>
  <el-form-item label="Base URL"><el-input v-model="form.baseUrl" /></el-form-item>
  <el-form-item label="API Key"><el-input v-model="form.apiKey" type="password" show-password :placeholder="form.apiKeyMask || '请输入 API Key'" /></el-form-item>
  <el-form-item label="文本模型"><el-input v-model="form.textModel" /></el-form-item>
  <el-form-item label="视觉模型"><el-input v-model="form.visionModel" /></el-form-item>
  <el-form-item label="超时时间"><el-input-number v-model="form.timeoutSeconds" :min="5" :max="180" /></el-form-item>
  <el-form-item label="最大图片大小 MB"><el-input-number v-model="form.maxImageSizeMb" :min="1" :max="20" /></el-form-item>
  <el-button type="primary" @click="save">保存</el-button>
  <el-button @click="test">测试连接</el-button>
</el-form>
```

- [x] **Step 2: Add user AI preference control**

In `SystemSettingsView.vue`, add a compact settings block:

```vue
<el-form-item label="AI 错题保存模式">
  <el-radio-group v-model="form.aiWrongQuestionSaveMode">
    <el-radio-button label="DRAFT_CONFIRM">草稿确认</el-radio-button>
    <el-radio-button label="AUTO_SAVE">自动保存</el-radio-button>
  </el-radio-group>
</el-form-item>
```

Default must be `DRAFT_CONFIRM`.

- [x] **Step 3: Build frontend**

```powershell
cd frontend
npm run build
```

Expected: pass.

- [x] **Step 4: Commit**

```powershell
git add frontend/src/views/admin/AdminAiConfigView.vue frontend/src/views/settings/SystemSettingsView.vue
git commit -m "feat(ai): add ai configuration screens"
```

---

## Task 10: Documentation And Full Verification

**Files:**
- Modify: `docs/springboot-vue3-api.md`
- Modify: `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`
- Modify: `docs/superpowers/plans/2026-06-28-ai-assistant.md`

- [x] **Step 1: Update API docs**

Add endpoints to `docs/springboot-vue3-api.md` implemented API list:

```text
- GET /api/ai/conversations
- POST /api/ai/conversations
- GET /api/ai/conversations/{id}/messages
- POST /api/ai/conversations/{id}/messages
- POST /api/ai/plan-drafts/save
- POST /api/ai/wrong-question-drafts/save
- GET /api/admin/ai-config
- PUT /api/admin/ai-config
- POST /api/admin/ai-config/test
```

Document request/response shapes for AI assistant, admin AI config, and settings `aiWrongQuestionSaveMode`.

- [x] **Step 2: Update product design docs**

In `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`, add:

- AI 助手 page `/ai-assistant`.
- 管理后台 AI 配置 page `/admin/ai-config`.
- `ai_config`, `ai_conversation`, `ai_message` tables.
- AI can generate plan drafts and wrong question drafts.
- Admin config is global; users only set wrong-question save mode.

- [x] **Step 3: Run full backend verification**

```powershell
mvn -f backend/pom.xml test
```

Expected: all backend tests pass.

- [x] **Step 4: Run full frontend verification**

```powershell
cd frontend
npm run build
```

Expected: TypeScript and Vite build pass. Existing large chunk or VueUse comment warnings are acceptable if the build exits `0`.

- [ ] **Step 5: Optional local smoke test**

Skipped in this run: backend tests and frontend build passed, but no local browser login smoke test was started.
If backend and frontend dev servers are available:

1. Login as admin.
2. Open `/admin/ai-config`.
3. Save disabled config; page should save without API Key.
4. Open `/ai-assistant`; disabled AI should show “AI暂不可用”.
5. Login as student.
6. Open `/settings`; verify default AI wrong question mode is “草稿确认”.

- [x] **Step 6: Commit docs and final plan checkbox updates**

```powershell
git add docs/springboot-vue3-api.md docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md docs/superpowers/plans/2026-06-28-ai-assistant.md
git commit -m "docs(ai): document assistant api"
```

---

## Self-Review Notes

- Spec coverage: plan covers Spring AI dependency, single AI assistant entry, admin AI config, user AI preference, conversation history, plan draft save, wrong question draft save, API docs, and product docs.
- Scope boundary: administrator AI assistant has same learning-assistant abilities as students; no admin operations are implemented.
- Compatibility guard: Task 1 explicitly stops on Spring AI/Spring Boot dependency failure rather than upgrading Spring Boot.
- Security coverage: API Key is encrypted, masked on read, and admin-only; user data queries are scoped by JWT user id.
- Testing coverage: backend focused tests precede implementation for settings, AI wrong question helper, key cipher, config, conversation, parser, and assistant workflow; full backend and frontend verification happen before completion.
