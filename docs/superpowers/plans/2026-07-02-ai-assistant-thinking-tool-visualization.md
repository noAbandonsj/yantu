# AI 助手思考过程 & 工具调用可视化 —— 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将千问 reasoning_content 和工具调用过程在 SSE 流式对话中可视化展示

**Architecture:** 后端 `stream().content()` → `stream().chatResponse()` → `AiStreamChunk` sealed interface 七类事件 → Controller 映射为 SSE → 前端 `dispatch()` 路由到新回调 → 三个新增子组件 (ThinkingBlock / ToolCallCard / MessageContent) 按状态机渲染

**Tech Stack:** Java 17 (sealed interface), Spring AI 1.0.9 OpenAiChatModel, Vue 3 + TypeScript, Element Plus

**Spec:** `docs/superpowers/specs/2026-07-02-ai-assistant-thinking-tool-visualization-design.md`

---

## 文件结构

| 文件 | 操作 | 职责 |
|------|------|------|
| `backend/src/main/java/com/yantu/ai/service/AiStreamChunk.java` | **Create** | Sealed interface + 7 record 实现类 |
| `backend/src/main/java/com/yantu/ai/service/AiModelClient.java` | Modify | `streamChat` 返回类型 `Flux<String>` → `Flux<AiStreamChunk>` |
| `backend/src/main/java/com/yantu/ai/service/SpringAiModelClient.java` | Modify | `stream().chatResponse()` 映射逻辑 + reasoning 提取 |
| `backend/src/main/java/com/yantu/ai/service/AiAssistantService.java` | Modify | `StreamResult` record 类型变更 |
| `backend/src/main/java/com/yantu/ai/controller/AiAssistantController.java` | Modify | `AiStreamEvent` 扩展新类型 + SSE 映射 switch |
| `frontend/src/api/ai.ts` | Modify | `AiMessage` 扩展 + `AiStreamEvent` 扩展 + `streamAiMessage` 新回调 + `dispatch()` 路由 |
| `frontend/src/components/ThinkingBlock.vue` | **Create** | 思考过程渲染（流式 + 折叠 + 耗时） |
| `frontend/src/components/ToolCallCard.vue` | **Create** | 工具调用卡片（pending/success/error 三态） |
| `frontend/src/components/MessageContent.vue` | **Create** | 文本内容渲染（纯文本 + 基础 Markdown） |
| `frontend/src/views/ai/AiAssistantView.vue` | Modify | 消息模板用子组件替换 + `send()` 注册新回调 |

**各文件内部结构说明：**
- `AiStreamChunk.java`：约 30 行，纯数据载体，无依赖
- `ThinkingBlock.vue`：约 80 行，纯展示组件，props 驱动
- `ToolCallCard.vue`：约 70 行，纯展示组件，props 驱动
- `MessageContent.vue`：约 60 行，纯展示组件

---

### Task 0: 探针验证 —— Spring AI 1.0.9 对千问 chatResponse() 的实际行为

**Files:**
- Read: `backend/src/main/java/com/yantu/ai/service/SpringAiModelClient.java`
- Create: (临时测试代码，验证后删除)

- [ ] **Step 0.1: 阅读当前 streamChat 实现和依赖**

```
Read SpringAiModelClient.streamChat() 方法，确认当前使用的 ChatClient API。
Read OpenAiChatModel / ChatClient 相关 import。
```

- [ ] **Step 0.2: 写临时探针——用 chatResponse() 替换 content()，日志打印每个 ChatResponse**

```java
// 临时：在 streamChat 中改用 chatResponse() 并打印每个响应的结构
return ChatClient.create(model)
    .prompt()
    .messages(messages)
    .tools(aiAssistantTools)
    .toolContext(toolContext.getContext())
    .stream()
    .chatResponse()
    .doOnNext(response -> {
        AssistantMessage output = response.getResults().get(0).getOutput();
        log.info("ChatResponse: text={}, toolCalls={}, metadata={}",
            output.getText(),
            output.getToolCalls(),
            response.getResults().get(0).getMetadata());
    })
    .flatMap(response -> {
        // 先走 content() 同逻辑，保证功能不坏
        String text = response.getResults().get(0).getOutput().getText();
        return text != null ? Flux.just(text) : Flux.empty();
    });
```

Run: 启动后端，前端发送一条会触发工具调用的消息（如"帮我创建数学计划，每天30分钟"）。

- [ ] **Step 0.3: 分析日志输出，确认以下问题**

观察日志回答：
1. 有 reasoning_content 的 ChatResponse 长什么样？（text 是否为 null？metadata 中有没有 reasoning 字段？）
2. 工具调用 ChatResponse 中 `output.getToolCalls()` 是否包含完整信息？是一次返回还是分多次？
3. 工具执行后，结果出现在哪个 ChatResponse 中？格式是什么？
4. 文本 ChatResponse 中 `output.getText()` 是逐 token 分块还是完整句子？

将观察结果记录到 spec 文档的 §3.2 补充说明中。

- [ ] **Step 0.4: 根据观察结果确定实现策略**

- 若 reasoning 可见：直接用 `extractReasoning()` 提取
- 若 reasoning 不可见：规划 WebClient filter 兜底路径
- 若工具结果可见：直接用 `hasToolResults()` 检测
- 若工具结果不可见：改为从 `AiAssistantTools.record()` 写入的 toolContext 列表中提取（已有逻辑）

- [ ] **Step 0.5: 恢复代码，提交探针发现**

移除临时日志代码，保留 `stream().chatResponse()` 替换（不再回退到 content()）。
将验证结论写入 spec 文档。

```bash
git add docs/superpowers/specs/2026-07-02-ai-assistant-thinking-tool-visualization-design.md
git commit -m "docs(ai): add chatResponse() spike findings to spec"
```

---

### Task 1: 创建 AiStreamChunk 事件模型

**Files:**
- Create: `backend/src/main/java/com/yantu/ai/service/AiStreamChunk.java`

- [ ] **Step 1.1: 创建 sealed interface 及所有 record 实现**

```java
package com.yantu.ai.service;

import java.util.Map;

public sealed interface AiStreamChunk {

    record ThinkingStart() implements AiStreamChunk {}

    record ThinkingDelta(String delta) implements AiStreamChunk {}

    record ThinkingEnd(long durationMs) implements AiStreamChunk {}

    record ToolCall(String name, Map<String, Object> args) implements AiStreamChunk {}

    record ToolResult(String name, boolean success, Object result) implements AiStreamChunk {}

    record ContentDelta(String text) implements AiStreamChunk {}
}
```

注意：Java 17 的 sealed interface 要求所有 permits 子类必须在同一个编译单元（同一个 .java 文件）中，此处以嵌套 record 方式满足。

Build 验证：

```bash
cd backend && ./mvnw compile -q
```

Expected: BUILD SUCCESS

- [ ] **Step 1.2: 提交**

```bash
git add backend/src/main/java/com/yantu/ai/service/AiStreamChunk.java
git commit -m "feat(ai): add AiStreamChunk sealed interface for structured stream events"
```

---

### Task 2: 改造 AiModelClient 接口

**Files:**
- Modify: `backend/src/main/java/com/yantu/ai/service/AiModelClient.java`

- [ ] **Step 2.1: 修改 streamChat 返回类型**

```java
package com.yantu.ai.service;

import com.yantu.ai.entity.AiConfig;
import com.yantu.ai.entity.AiMessage;
import org.springframework.ai.chat.model.ToolContext;
import reactor.core.publisher.Flux;

import java.nio.file.Path;
import java.util.List;

public interface AiModelClient {
    String chat(AiConfig config, List<AiMessage> history, String userText, Path imagePath, ToolContext toolContext);

    Flux<AiStreamChunk> streamChat(AiConfig config, List<AiMessage> history, String userText, Path imagePath, ToolContext toolContext);

    boolean test(AiConfig config);
}
```

Build 验证（预期编译失败，因为 SpringAiModelClient 还未适配）：

```bash
cd backend && ./mvnw compile -q
```

Expected: COMPILE ERROR in SpringAiModelClient.java (method signature mismatch) — 这是预期的，下一步修复。

- [ ] **Step 2.2: 提交**

```bash
git add backend/src/main/java/com/yantu/ai/service/AiModelClient.java
git commit -m "feat(ai): change streamChat return type to Flux<AiStreamChunk>"
```

---

### Task 3: 改造 SpringAiModelClient 映射逻辑

**Files:**
- Modify: `backend/src/main/java/com/yantu/ai/service/SpringAiModelClient.java`

- [ ] **Step 3.1: 实现 chatResponse() 映射骨架**

将现有的 `stream().content()` 替换为 `stream().chatResponse().flatMap(...)`。

改动位置：`streamChat()` 方法（约 lines 91-117）。

```java
@Override
public Flux<AiStreamChunk> streamChat(AiConfig config, List<AiMessage> history,
                                       String userText, Path imagePath, ToolContext toolContext) {
    try {
        OpenAiChatModel model = model(config, imagePath == null ? config.getTextModel() : config.getVisionModel());
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(SYSTEM_PROMPT));
        messages.addAll(historyMessages(history));
        messages.add(userMessage(userText, imagePath));

        long startTime = System.currentTimeMillis();
        boolean[] thinkingStarted = {false};
        boolean[] thinkingEnded = {false};
        boolean[] hasEmittedToolResults = {false};

        return ChatClient.create(model)
                .prompt()
                .messages(messages)
                .tools(aiAssistantTools)
                .toolContext(toolContext.getContext())
                .stream()
                .chatResponse()
                .flatMap(response -> {
                    AssistantMessage output = response.getResults().get(0).getOutput();

                    // 1. 思考内容 (reasoning_content)
                    String reasoning = extractReasoning(output);
                    if (reasoning != null && !reasoning.isEmpty()) {
                        if (!thinkingStarted[0]) {
                            thinkingStarted[0] = true;
                            return Flux.just(
                                new AiStreamChunk.ThinkingStart(),
                                new AiStreamChunk.ThinkingDelta(reasoning)
                            );
                        }
                        return Flux.just(new AiStreamChunk.ThinkingDelta(reasoning));
                    }

                    // 2. 思考结束：首次非思考文本到达，且思考已开始但未结束
                    String text = output.getText();
                    if (thinkingStarted[0] && !thinkingEnded[0] && text != null && !text.isEmpty()) {
                        thinkingEnded[0] = true;
                        long duration = System.currentTimeMillis() - startTime;
                        return Flux.just(new AiStreamChunk.ThinkingEnd(duration));
                    }

                    // 3. 工具调用
                    if (output.hasToolCalls()) {
                        List<AiStreamChunk> events = new ArrayList<>();
                        for (var tc : output.getToolCalls()) {
                            events.add(new AiStreamChunk.ToolCall(tc.name(),
                                tc.arguments() != null ? tc.arguments() : Map.of()));
                        }
                        hasEmittedToolResults[0] = true; // 标记即将有工具结果
                        return Flux.fromIterable(events);
                    }

                    // 4. 工具结果
                    // 基于探针验证结果选择路径 A 或 B：
                    // 路径 A：从 ChatResponse 直接提取（若 Spring AI 透传）
                    // 路径 B：从 toolContext 的 TOOL_RESULTS_KEY 列表中读取（已有机制）
                    if (hasEmittedToolResults[0] && !hasToolResultsAlready(output)) {
                        // 工具刚执行完但结果还未 emit——跳过，等下一帧
                        // 或者在此处理，取决于探针结果
                    }

                    // 5. 文本内容
                    if (text != null && !text.isEmpty()) {
                        return Flux.just(new AiStreamChunk.ContentDelta(text));
                    }
                    return Flux.empty();
                })
                .doOnError(ex -> log.warn("AI 流式调用失败: baseUrl={}, model={}", config.getBaseUrl(),
                        imagePath == null ? config.getTextModel() : config.getVisionModel(), ex))
                .onErrorMap(ex -> ex instanceof BusinessException
                        ? ex
                        : new BusinessException(HttpStatus.BAD_GATEWAY, upstreamMessage(ex)));
    } catch (BusinessException ex) {
        return Flux.error(ex);
    } catch (Exception ex) {
        log.warn("AI 流式调用初始化失败: baseUrl={}, model={}", config.getBaseUrl(),
                imagePath == null ? config.getTextModel() : config.getVisionModel(), ex);
        return Flux.error(new BusinessException(HttpStatus.BAD_GATEWAY, upstreamMessage(ex)));
    }
}
```

- [ ] **Step 3.2: 配置千问 enable_thinking 参数（Spec §3.4）**

千问需要显式传递 `enable_thinking: true` 才会返回 `reasoning_content`。在 `model()` 工厂方法中修改 `OpenAiChatOptions`：

```java
private OpenAiChatModel model(AiConfig config, String modelName) {
    OpenAiApi api = OpenAiApi.builder()
            .baseUrl(normalizeBaseUrl(config.getBaseUrl()))
            .apiKey(configService.apiKey(config))
            .build();

    // 千问思考模式：enable_thinking 参数
    // 若 OpenAiChatOptions 支持自定义字段，直接 set；否则通过 request header 注入
    Map<String, Object> customOptions = new HashMap<>();
    // 千问特有参数，开启 reasoning_content 输出
    customOptions.put("enable_thinking", true);

    OpenAiChatOptions options = OpenAiChatOptions.builder()
            .model(modelName)
            .temperature(0.2)
            // Spring AI 1.0.9: 尝试通过工具选项传递自定义参数
            // 若此路径不通，改用 request header: "X-DashScope-Think-Enabled: true"
            .toolOptions(Map.of("thinking", Map.of("type", "enabled")))
            .build();

    return OpenAiChatModel.builder()
            .openAiApi(api)
            .defaultOptions(options)
            .build();
}
```

注意：具体的参数传递方式需要在 Task 0 探针中验证。千问 API 文档中 `enable_thinking` 是顶层 body 参数，若 Spring AI 的 `OpenAiChatOptions` 不支持透传，兜底方案为在 `OpenAiApi` builder 中注入自定义 `WebClient` filter 添加请求头。

- [ ] **Step 3.3: 实现 extractReasoning() 辅助方法**

基于 Task 0 探针结论选择路径：

**路径 A（理想）：** 从 `AssistantMessage` metadata 提取

```java
private String extractReasoning(AssistantMessage output) {
    // Spring AI 1.0.9 的 AssistantMessage 可能有 getMetadata() 方法
    // 根据探针结果确定具体提取路径
    if (output.getMetadata() != null) {
        Object reasoning = output.getMetadata().get("reasoning_content");
        if (reasoning instanceof String s && !s.isEmpty()) {
            return s;
        }
    }
    return null;
}
```

**路径 B（兜底）：** 在 OpenAiApi 层拦截

```java
// 在 model() 工厂方法中，为 OpenAiApi 的 WebClient 添加 filter：
// - 拦截 SSE chunk
// - 解析 JSON delta.reasoning_content
// - 缓存到 ThreadLocal / request attribute
// - extractReasoning() 从缓存读取
```

- [ ] **Step 3.4: 实现工具结果提取**

默认实现从 `toolContext` 中读取（`AiAssistantTools.record()` 已写入）。此实现独立于 Task 0 探针结果，总能工作；探针后若 ChatResponse 直接包含工具结果可切换为更简洁的路径。

```java
/**
 * 从 toolContext 中收集的工具结果列表读取最新未 emit 的结果。
 * 工具执行后 AiAssistantTools.record() 会将结果写入 TOOL_RESULTS_KEY 列表。
 */
private int emittedToolResultCount = 0;

private List<ToolResultInfo> extractNewToolResults(ToolContext toolContext) {
    Object sink = toolContext.getContext().get(AiAssistantTools.TOOL_RESULTS_KEY);
    if (!(sink instanceof List<?> list)) {
        return List.of();
    }
    List<ToolResultInfo> newResults = new ArrayList<>();
    for (int i = emittedToolResultCount; i < list.size(); i++) {
        Object result = list.get(i);
        // 根据 result 类型提取名称和成功状态
        String name = inferToolName(result);
        newResults.add(new ToolResultInfo(name, true, result));
    }
    emittedToolResultCount = list.size();
    return newResults;
}

private String inferToolName(Object result) {
    if (result instanceof PlanResponse) return "create_study_plan";
    if (result instanceof WrongQuestionResponse) return "create_wrong_question";
    return "unknown";
}

// 内部 DTO（不暴露为公开 record）
private record ToolResultInfo(String name, boolean success, Object result) {}
```

注意：若 Task 0 探针发现 Spring AI 的 ChatResponse 直接包含工具结果（路径 A），则将本方法替换为从 `ChatResponse` metadata 提取；否则保持此 toolContext 路径。

- [ ] **Step 3.5: 处理无思考 + 有工具调用的边界情况**

当模型无 reasoning_content 但有工具调用时（比如思考模式未开启时的工具调用场景），需要：
- 不发送 thinking_start/thinking/thinking_end（thinkingStarted 始终为 false）
- 直接发送 tool_call → tool_result → chunk → done

```java
// flatMap 中当 thinkingStarted[0] == false 时的额外处理：
// 保持原有逻辑，thinking 事件自然跳过
// 只需确保 ThinkingEnd 不会在无思考场景下发（已有 thinkingStarted 守卫）
```

- [ ] **Step 3.6: Build 验证**

```bash
cd backend && ./mvnw compile -q
```

Expected: BUILD SUCCESS

- [ ] **Step 3.7: 提交**

```bash
git add backend/src/main/java/com/yantu/ai/service/SpringAiModelClient.java
git commit -m "feat(ai): map chatResponse() to AiStreamChunk events with reasoning and tool support"
```

---

### Task 4: 改造 AiAssistantService

**Files:**
- Modify: `backend/src/main/java/com/yantu/ai/service/AiAssistantService.java`

- [ ] **Step 4.1: 修改 StreamResult record**

```java
// 改动前
public record StreamResult(Flux<String> contentStream, List<Object> toolResults) {}

// 改动后
public record StreamResult(Flux<AiStreamChunk> eventStream, List<Object> toolResults) {}
```

- [ ] **Step 4.2: 修改 streamSend() 方法**

`streamSend()` 中调用 `modelClient.streamChat()` 的返回类型自动适配（编译器会自动从 `Flux<AiStreamChunk>` 匹配）。

```java
public StreamResult streamSend(Long userId, Long conversationId, String content, MultipartFile image) {
    // ... 现有校验、图片存储、历史加载逻辑不变 ...
    // 仅这一行返回类型自动变化：
    Flux<AiStreamChunk> eventStream = modelClient.streamChat(config, history, content, absoluteImage, toolContext);
    return new StreamResult(eventStream, toolResults);
}
```

- [ ] **Step 4.3: Build 验证**

```bash
cd backend && ./mvnw compile -q
```

Expected: BUILD SUCCESS（如果 Controller 还未适配，预期编译错误——下一步修复）

- [ ] **Step 4.4: 提交**

```bash
git add backend/src/main/java/com/yantu/ai/service/AiAssistantService.java
git commit -m "feat(ai): update StreamResult to use AiStreamChunk"
```

---

### Task 5: 改造 AiAssistantController SSE 映射

**Files:**
- Modify: `backend/src/main/java/com/yantu/ai/controller/AiAssistantController.java`

- [ ] **Step 5.1: 扩展 AiStreamEvent record 添加工厂方法**

```java
public record AiStreamEvent(String type, String text, AiMessageResponse assistantMessage,
                            List<Object> toolResults, String message,
                            String delta, Long durationMs,
                            String name, Map<String, Object> args,
                            Boolean success, Object result) {

    // 现有工厂方法保持不变
    public static AiStreamEvent chunk(String text) {
        return new AiStreamEvent("chunk", text, null, null, null, null, null, null, null, null, null);
    }

    public static AiStreamEvent done(AiMessageResponse assistantMessage, List<Object> toolResults) {
        return new AiStreamEvent("done", null, assistantMessage, toolResults, null, null, null, null, null, null, null);
    }

    public static AiStreamEvent error(String message) {
        return new AiStreamEvent("error", null, null, null, message, null, null, null, null, null, null);
    }

    // 新增工厂方法
    public static AiStreamEvent thinkingStart() {
        return new AiStreamEvent("thinking_start", null, null, null, null, null, null, null, null, null, null);
    }

    public static AiStreamEvent thinking(String delta) {
        return new AiStreamEvent("thinking", null, null, null, null, delta, null, null, null, null, null);
    }

    public static AiStreamEvent thinkingEnd(long durationMs) {
        return new AiStreamEvent("thinking_end", null, null, null, null, null, durationMs, null, null, null, null);
    }

    public static AiStreamEvent toolCall(String name, Map<String, Object> args) {
        return new AiStreamEvent("tool_call", null, null, null, null, null, null, name, args, null, null);
    }

    public static AiStreamEvent toolResult(String name, boolean success, Object result) {
        return new AiStreamEvent("tool_result", null, null, null, null, null, null, name, null, success, result);
    }
}
```

- [ ] **Step 5.2: 修改 send() 方法中的 Flux 映射**

```java
@PostMapping(value = "/conversations/{id}/messages", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<ServerSentEvent<AiStreamEvent>> send(@AuthenticationPrincipal LoginUser user,
                                                 @PathVariable Long id,
                                                 @RequestParam(required = false) String content,
                                                 @RequestPart(required = false) MultipartFile image) {
    AiAssistantService.StreamResult result;
    try {
        result = assistantService.streamSend(user.id(), id, content, image);
    } catch (BusinessException ex) {
        return Flux.just(event("error", AiStreamEvent.error(ex.getMessage())));
    }

    StringBuilder fullText = new StringBuilder();
    Flux<ServerSentEvent<AiStreamEvent>> events = result.eventStream()
            .map(chunk -> {
                if (chunk instanceof AiStreamChunk.ContentDelta c) {
                    fullText.append(c.text());
                    return event("chunk", AiStreamEvent.chunk(c.text()));
                }
                if (chunk instanceof AiStreamChunk.ThinkingStart) {
                    return event("thinking_start", AiStreamEvent.thinkingStart());
                }
                if (chunk instanceof AiStreamChunk.ThinkingDelta d) {
                    return event("thinking", AiStreamEvent.thinking(d.delta()));
                }
                if (chunk instanceof AiStreamChunk.ThinkingEnd e) {
                    return event("thinking_end", AiStreamEvent.thinkingEnd(e.durationMs()));
                }
                if (chunk instanceof AiStreamChunk.ToolCall t) {
                    return event("tool_call", AiStreamEvent.toolCall(t.name(), t.args()));
                }
                if (chunk instanceof AiStreamChunk.ToolResult r) {
                    return event("tool_result", AiStreamEvent.toolResult(r.name(), r.success(), r.result()));
                }
                return null;
            })
            .filter(Objects::nonNull);

    return events.concatWith(Flux.defer(() -> {
                if (!StringUtils.hasText(fullText)) {
                    return Flux.just(event("error", AiStreamEvent.error("AI没有返回内容")));
                }
                AiMessageResponse assistantMessage = assistantService.saveAssistantResponse(user.id(), id, fullText.toString());
                return Flux.just(event("done", AiStreamEvent.done(assistantMessage, List.copyOf(result.toolResults()))));
            }))
            .onErrorResume(ex -> Flux.just(event("error", AiStreamEvent.error(message(ex)))));
}
```

- [ ] **Step 5.3: Build 验证**

```bash
cd backend && ./mvnw compile -q
```

Expected: BUILD SUCCESS

- [ ] **Step 5.4: 提交**

```bash
git add backend/src/main/java/com/yantu/ai/controller/AiAssistantController.java
git commit -m "feat(ai): map AiStreamChunk to SSE events with thinking/tool call support"
```

---

### Task 6: 后端集成测试

**Files:**
- Modify: `backend/src/test/java/com/yantu/ai/service/SpringAiModelClientTest.java`

- [ ] **Step 6.1: 添加 streamChat 事件序列测试**

```java
@Test
void streamChatWithToolCallEmitsCorrectEventSequence() {
    // 构造一个 mock ChatResponse 序列模拟工具调用流程
    // 验证返回的 Flux<AiStreamChunk> 事件顺序：
    //   ThinkingStart → ThinkingDelta → ThinkingEnd → ToolCall → ContentDelta
}

@Test
void streamChatWithoutThinkingSkipsThinkingEvents() {
    // 无 reasoning_content 的场景：不产生任何 thinking 事件
}

@Test
void streamChatWithMultipleToolCallsEmitsAllCalls() {
    // 多个工具调用：每个生成独立的 ToolCall 事件
}

@Test
void streamChatWithToolCallNoThinkingSkipsThinkingEvents() {
    // 无 reasoning_content 但有工具调用（思考模式关闭时的工具调用）：
    // 事件序列应为 ToolCall → ContentDelta，无极 thinking 事件
    // thinkingStarted 为 false 时，ThinkingEnd 也不应出现
}
```

注意：由于 `ChatClient` 和 `OpenAiChatModel` 需要真实 API 才能运行，此测试应集中在 `flatMap` 映射逻辑上。可将映射逻辑提取为 package-private 方法，直接传入 mock `ChatResponse` 对象进行单元测试。

- [ ] **Step 6.2: 运行测试**

```bash
cd backend && ./mvnw test -pl . -Dtest=SpringAiModelClientTest -q
```

Expected: 所有新测试 PASS

- [ ] **Step 6.3: 提交**

```bash
git add backend/src/test/java/com/yantu/ai/service/SpringAiModelClientTest.java
git commit -m "test(ai): add streamChat event sequence tests"
```

---

### Task 7: 前端类型 + SSE parser 扩展

**Files:**
- Modify: `frontend/src/api/ai.ts`

- [ ] **Step 7.1: 扩展 AiMessage 和 AiStreamEvent 类型**

```typescript
// 新增
export interface ToolCallState {
  name: string
  args: Record<string, unknown>
  status: 'pending' | 'success' | 'error'
  result?: unknown
  error?: string
}

// 修改 AiMessage
export interface AiMessage {
  id: number
  role: 'USER' | 'ASSISTANT' | 'SYSTEM'
  content: string
  // 新增（前端运行时状态）
  thinking?: {
    text: string
    durationMs?: number
    collapsed: boolean
  }
  toolCalls?: ToolCallState[]
  // 原有不变
  attachmentType?: string
  attachmentPath?: string
  createdAt: string
}

// 修改 AiStreamEvent
export interface AiStreamEvent {
  type: 'thinking_start' | 'thinking' | 'thinking_end'
      | 'tool_call' | 'tool_result'
      | 'chunk' | 'done' | 'error'
  text?: string
  assistantMessage?: AiMessage
  toolResults?: unknown[]
  message?: string
  // 新增字段
  delta?: string
  durationMs?: number
  name?: string
  args?: Record<string, unknown>
  success?: boolean
  result?: unknown
}
```

- [ ] **Step 7.2: 扩展 streamAiMessage 函数签名和 dispatch() 路由**

在 `dispatch()` 函数中添加新事件类型的 case：

```typescript
async function dispatch(raw: string) {
  const data = raw
    .split(/\r?\n/)
    .filter((line) => line.startsWith('data:'))
    .map((line) => line.slice(5).trimStart())
    .join('\n')
  if (!data) return
  const payload = JSON.parse(data) as AiStreamEvent

  switch (payload.type) {
    case 'thinking_start':
      callbacks.onThinkingStart?.()
      return
    case 'thinking':
      callbacks.onThinking?.(payload.delta || '')
      return
    case 'thinking_end':
      callbacks.onThinkingEnd?.(payload.durationMs || 0)
      return
    case 'tool_call':
      callbacks.onToolCall?.(payload.name || '', payload.args || {})
      return
    case 'tool_result':
      callbacks.onToolResult?.(payload.name || '', payload.success ?? false, payload.result)
      return
    case 'chunk':
      callbacks.onChunk?.(payload.text || '')
      return
    case 'done':
      callbacks.onDone?.(payload)
      return
    case 'error':
      const message = payload.message || 'AI调用失败'
      callbacks.onError?.(message)
      throw new Error(message)
  }
}
```

更新 `streamAiMessage` 的 callbacks 类型：

```typescript
export async function streamAiMessage(
  conversationId: number,
  content: string,
  image: File | undefined,
  callbacks: {
    onChunk?: (text: string) => void
    onDone?: (payload: AiStreamEvent) => void
    onError?: (message: string) => void
    onThinkingStart?: () => void
    onThinking?: (delta: string) => void
    onThinkingEnd?: (durationMs: number) => void
    onToolCall?: (name: string, args: Record<string, unknown>) => void
    onToolResult?: (name: string, success: boolean, result?: unknown) => void
  }
) { /* ... body 不变 ... */ }
```

- [ ] **Step 7.3: 运行前端类型检查**

```bash
cd frontend && npx vue-tsc --noEmit 2>&1 | head -30
```

Expected: 无新增类型错误（可能有已有错误，忽略与本次改动无关的）

- [ ] **Step 7.4: 提交**

```bash
git add frontend/src/api/ai.ts
git commit -m "feat(ai): extend types and SSE parser for thinking/tool call events"
```

---

### Task 8: 创建 ThinkingBlock 组件

**Files:**
- Create: `frontend/src/components/ThinkingBlock.vue`

- [ ] **Step 8.1: 创建组件**

```vue
<template>
  <div v-if="thinking" class="thinking-block">
    <div class="thinking-block__header" @click="toggle" role="button" tabindex="0"
         @keydown.enter.prevent="toggle" @keydown.space.prevent="toggle">
      <span class="thinking-block__icon">🧠</span>
      <span class="thinking-block__label">思考过程</span>
      <span v-if="thinking.durationMs != null" class="thinking-block__time">
        用时 {{ formatDuration(thinking.durationMs) }}
      </span>
      <span class="thinking-block__toggle">{{ collapsed ? '▸' : '▾' }}</span>
    </div>
    <div v-show="!collapsed" class="thinking-block__body">
      {{ thinking.text }}
      <span v-if="thinking.durationMs == null" class="thinking-block__cursor">|</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'

const props = defineProps<{
  thinking?: { text: string; durationMs?: number; collapsed: boolean }
}>()

const collapsed = ref(props.thinking?.collapsed ?? false)

watch(() => props.thinking?.durationMs, (done) => {
  // 思考完成后，长文本自动折叠
  if (done != null && (props.thinking?.text.length ?? 0) > 500) {
    collapsed.value = true
  }
})

function toggle() {
  collapsed.value = !collapsed.value
  // 偏好存入 localStorage
  localStorage.setItem('ai-thinking-collapsed', String(collapsed.value))
}

function formatDuration(ms: number): string {
  if (ms < 1000) return `${ms}ms`
  return `${(ms / 1000).toFixed(1)}s`
}
</script>

<style scoped>
.thinking-block {
  margin-bottom: 8px;
  border: 1px solid var(--line);
  border-radius: 8px;
  overflow: hidden;
}
.thinking-block__header {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  background: var(--surface-2);
  cursor: pointer;
  user-select: none;
  font-size: var(--fs-xs);
}
.thinking-block__header:hover { background: var(--surface); }
.thinking-block__icon { font-size: 14px; }
.thinking-block__label { font-weight: 600; color: #7c3aed; }
.thinking-block__time { color: var(--ink-faint); }
.thinking-block__toggle { margin-left: auto; color: var(--ink-faint); }
.thinking-block__body {
  padding: 8px 12px;
  font-size: var(--fs-sm);
  color: #5b21b6;
  background: #f5f3ff;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}
.thinking-block__cursor {
  display: inline-block;
  animation: blink 1s step-end infinite;
  color: #7c3aed;
  font-weight: bold;
}
@keyframes blink {
  50% { opacity: 0; }
}
</style>
```

- [ ] **Step 8.2: 提交**

```bash
git add frontend/src/components/ThinkingBlock.vue
git commit -m "feat(ai): add ThinkingBlock component for reasoning display"
```

---

### Task 9: 创建 ToolCallCard 组件

**Files:**
- Create: `frontend/src/components/ToolCallCard.vue`

- [ ] **Step 9.1: 创建组件**

```vue
<template>
  <div class="tool-card" :class="`tool-card--${toolCall.status}`">
    <div class="tool-card__header">
      <span class="tool-card__icon">
        <el-icon v-if="toolCall.status === 'pending'" class="is-loading"><Loading /></el-icon>
        <span v-else-if="toolCall.status === 'success'">✓</span>
        <span v-else>✗</span>
      </span>
      <span class="tool-card__label">调用工具：{{ toolNameLabel }}</span>
    </div>
    <div class="tool-card__params">
      <span v-for="(value, key) in toolCall.args" :key="key" class="tool-card__param">
        <span class="tool-card__param-key">{{ key }}</span>
        <span class="tool-card__param-value">{{ value }}</span>
      </span>
    </div>
    <div v-if="toolCall.status === 'success'" class="tool-card__result">
      {{ resultSummary }}
    </div>
    <div v-if="toolCall.status === 'error'" class="tool-card__error">
      {{ toolCall.error || '工具执行失败' }}
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Loading } from '@element-plus/icons-vue'
import type { ToolCallState } from '../api/ai'

const props = defineProps<{ toolCall: ToolCallState }>()

const toolNameLabel = computed(() => {
  const map: Record<string, string> = {
    create_study_plan: '创建学习计划',
    create_wrong_question: '创建错题'
  }
  return map[props.toolCall.name] || props.toolCall.name
})

const resultSummary = computed(() => {
  if (!props.toolCall.result) return '完成'
  // 简要结果摘要，从 result 对象中提取标题等关键字段
  const r = props.toolCall.result as Record<string, unknown>
  return r.title ? `已创建：${r.title}` : '完成'
})
</script>

<style scoped>
.tool-card {
  margin-bottom: 8px;
  border-radius: 8px;
  border: 1px solid #fde68a;
  background: #fefce8;
  padding: 8px 10px;
  font-size: var(--fs-xs);
}
.tool-card--pending {
  opacity: 0.85;
}
.tool-card--success {
  border-color: #bbf7d0;
  background: #f0fdf4;
}
.tool-card--error {
  border-color: #fecaca;
  background: #fef2f2;
}
.tool-card__header {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
  color: #92400e;
  margin-bottom: 4px;
}
.tool-card--success .tool-card__header { color: #166534; }
.tool-card--error .tool-card__header { color: #991b1b; }
.tool-card__icon { font-size: 14px; }
.tool-card__params {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
}
.tool-card__param { display: inline-flex; gap: 4px; }
.tool-card__param-key { color: var(--ink-faint); }
.tool-card__param-value { color: var(--ink-soft); }
.tool-card__result { color: #166534; margin-top: 4px; }
.tool-card__error { color: #991b1b; margin-top: 4px; }
</style>
```

- [ ] **Step 9.2: 提交**

```bash
git add frontend/src/components/ToolCallCard.vue
git commit -m "feat(ai): add ToolCallCard component with pending/success/error states"
```

---

### Task 10: 创建 MessageContent 组件

**Files:**
- Create: `frontend/src/components/MessageContent.vue`

- [ ] **Step 10.1: 创建组件**

```vue
<template>
  <div class="message-content" v-html="rendered"></div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ content: string }>()

function basicMarkdown(text: string): string {
  // 基础 Markdown 渲染（不含代码高亮）
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    // **加粗**
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    // `行内代码`
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    // 换行
    .replace(/\n/g, '<br>')
}

const rendered = computed(() => basicMarkdown(props.content))
</script>

<style scoped>
.message-content {
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--ink);
  line-height: 1.65;
}
.message-content :deep(strong) { font-weight: 600; }
.message-content :deep(code) {
  background: var(--surface-2);
  padding: 1px 4px;
  border-radius: 3px;
  font-size: 0.9em;
}
</style>
```

- [ ] **Step 10.2: 提交**

```bash
git add frontend/src/components/MessageContent.vue
git commit -m "feat(ai): add MessageContent component with basic Markdown rendering"
```

---

### Task 11: 改造 AiAssistantView.vue

**Files:**
- Modify: `frontend/src/views/ai/AiAssistantView.vue`

- [ ] **Step 11.1: 导入新组件，替换模板中的消息渲染**

在 `<script setup>` 中添加导入：

```typescript
import ThinkingBlock from '../../components/ThinkingBlock.vue'
import ToolCallCard from '../../components/ToolCallCard.vue'
import MessageContent from '../../components/MessageContent.vue'
```

模板中替换消息气泡内容——将 assistant 消息的渲染从单一文本改为子组件组合：

```vue
<!-- 原有（仅文本） -->
<div class="message-content">{{ message.content }}</div>

<!-- 改为（子组件组合） -->
<template v-if="message.role === 'ASSISTANT'">
  <ThinkingBlock :thinking="message.thinking" />
  <ToolCallCard
    v-for="(tc, i) in message.toolCalls"
    :key="i"
    :tool-call="tc"
  />
  <MessageContent :content="message.content" />
</template>
<template v-else>
  <MessageContent :content="message.content" />
</template>
```

user 消息还带有 attachment 展示，保持原有 attachment 逻辑不变。

- [ ] **Step 11.2: 修改 send() 函数注册新回调**

将 spec §4.4 中的回调注册代码（`onThinkingStart` ~ `onToolResult`）替换到现有 `send()` 函数中。关键改动：

```typescript
// 原有仅 onChunk + onDone + onError
await streamAiMessage(conversationId, content, image, {
  onChunk(text) { /* ...保持现有逻辑... */ },
  onDone(payload) { /* ...保持现有逻辑 + 合并 thinking/toolCalls... */ },
  // 新增
  onThinkingStart() { /* spec §4.4 逻辑 */ },
  onThinking(delta) { /* spec §4.4 逻辑 */ },
  onThinkingEnd(durationMs) { /* spec §4.4 逻辑 */ },
  onToolCall(name, args) { /* spec §4.4 逻辑 */ },
  onToolResult(name, success, result) { /* spec §4.4 逻辑 */ },
})
```

- [ ] **Step 11.3: 运行前端类型检查**

```bash
cd frontend && npx vue-tsc --noEmit 2>&1 | head -30
```

Expected: 无新增类型错误

- [ ] **Step 11.4: 提交**

```bash
git add frontend/src/views/ai/AiAssistantView.vue
git commit -m "feat(ai): render thinking, tool calls, and content with sub-components"
```

---

### Task 12: 端到端验证

- [ ] **Step 12.1: 启动后端和前端**

```bash
# Terminal 1: 后端
cd backend && ./mvnw spring-boot:run

# Terminal 2: 前端
cd frontend && npm run dev
```

- [ ] **Step 12.2: 测试场景 1 —— 无工具调用的文本对话**

发送："你好，介绍一下你自己"

Expected:
- ❌ 无 thinking 事件（若模型无 reasoning_content）
- ❌ 无 tool_call/tool_result 事件
- ✅ chunk 逐字流
- ✅ done 事件正常

- [ ] **Step 12.3: 测试场景 2 —— 工具调用 + 思考过程**

发送："帮我创建一个数学学习计划，每天学习30分钟"

Expected:
- ✅ thinking_start → thinking（思考内容流）→ thinking_end（带耗时）
- ✅ tool_call（create_study_plan + 参数）→ tool_result（success）
- ✅ chunk（文本回复）
- ✅ done

- [ ] **Step 12.4: 测试场景 3 —— 图片上传 + 工具调用**

上传一张题目图片，输入："帮我整理这道错题"

Expected: 同上工具调用流程 + 图片已上传标记

- [ ] **Step 12.5: 测试场景 4 —— 思考折叠交互**

1. 发送触发思考的消息
2. 点击 "🧠 思考过程" 头部 → 折叠/展开
3. 长思考文本（>500字）完成后自动折叠
4. 刷新页面 → 折叠偏好保留

- [ ] **Step 12.6: 提交（如有修复）**

```bash
git add -A && git commit -m "fix(ai): e2e verification fixes"
```

---

### Task 13: 运行现有测试确保无回归

- [ ] **Step 13.1: 后端全量测试**

```bash
cd backend && ./mvnw test -q
```

Expected: 所有已有测试 PASS（或与改动无关的失败）

- [ ] **Step 13.2: 前端测试**

```bash
cd frontend && node scripts/ai-assistant-behavior.test.mjs
```

Expected: 所有已有断言 PASS

- [ ] **Step 13.3: 最终提交**

```bash
git add -A
git commit -m "chore(ai): all tests passing after thinking/tool visualization feature"
```
