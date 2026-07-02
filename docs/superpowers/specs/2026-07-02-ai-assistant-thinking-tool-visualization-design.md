# AI 助手流式对话体验增强 —— 思考过程 & 工具调用可视化

> 设计规格文档  
> 日期：2026-07-02  
> 状态：设计完成，待实现

## 1. 背景与目标

### 1.1 当前问题

AI 助手已实现 SSE 流式对话和 Function Calling（创建学习计划、创建错题），但存在两个体验缺失：

1. **模型思考过程不可见**：千问模型开启了思考模式后，会返回 `reasoning_content`（推理过程），但当前 `stream().content()` 丢弃了这些信息，用户只看到最终文本，等待期间一片空白。
2. **工具调用完全黑盒**：`create_study_plan` 和 `create_wrong_question` 的调用过程对用户不可见，用户不知道 AI 做了什么、创建了什么，`toolResults` 虽然随 `done` 事件返回但从未展示。

### 1.2 目标

- 将千问模型的 `reasoning_content` 作为"思考过程"流式展示给用户
- 将工具调用（名称、参数、结果）以卡片形式可视化
- 将 SSE 事件协议从 3 种（chunk/done/error）扩展为 7 种
- 保持现有同步接口 `chat()` 不变，仅改造流式路径

## 2. SSE 事件协议

### 2.1 完整事件序列

```
用户发送消息
    ↓
thinking_start    — 开始思考
thinking  × N     — 思考内容逐字流
thinking_end      — 思考结束，附耗时
tool_call         — 模型请求工具调用（含名称、参数）
tool_result       — 工具执行结果
chunk  × N        — 文本内容逐字流（保持现有行为）
done              — 最终消息落库 + toolResults 汇总
error             — 异常（保持现有行为）
```

### 2.2 事件载荷定义

```java
// AiStreamChunk sealed interface（后端内部事件模型）
sealed interface AiStreamChunk {
    record ThinkingStart()                          implements AiStreamChunk {}
    record ThinkingDelta(String delta)              implements AiStreamChunk {}
    record ThinkingEnd(long durationMs)             implements AiStreamChunk {}
    record ToolCall(String name, Map<String,Object> args) implements AiStreamChunk {}
    record ToolResult(String name, boolean success, Object result) implements AiStreamChunk {}
    record ContentDelta(String text)                implements AiStreamChunk {}
    record Error(String message)                    implements AiStreamChunk {}
}
```

```typescript
// 前端对应类型
type AiStreamEventType = 
  | 'thinking_start' | 'thinking' | 'thinking_end'
  | 'tool_call' | 'tool_result'
  | 'chunk' | 'done' | 'error'

interface AiStreamEvent {
  type: AiStreamEventType
  delta?: string          // thinking + chunk 事件
  durationMs?: number     // thinking_end 事件
  name?: string           // tool_call + tool_result 事件
  args?: Record<string, unknown>  // tool_call 事件
  success?: boolean       // tool_result 事件
  result?: unknown        // tool_result 事件
  text?: string           // chunk 事件（兼容现有）
  assistantMessage?: AiMessage  // done 事件
  toolResults?: unknown[]       // done 事件
  message?: string        // error 事件
}
```

## 3. 后端改动

### 3.1 AiModelClient 接口

```java
public interface AiModelClient {
    // 新增：返回结构化事件流
    Flux<AiStreamChunk> streamChat(AiConfig config, List<AiMessage> history,
                                    String userText, Path imagePath, ToolContext toolContext);

    // 保留不变
    String chat(AiConfig config, List<AiMessage> history, String userText, Path imagePath, ToolContext toolContext);
    boolean test(AiConfig config);
}
```

### 3.2 SpringAiModelClient.streamChat()

核心改造：`stream().content()` → `stream().chatResponse()`。

#### 3.2.1 理解 Spring AI 的 chatResponse() 流式行为

当模型中转工具调用时，`chatResponse()` 的 `Flux<ChatResponse>` 会产生以下序列：

```
ChatResponse #1: AssistantMessage(reasoning_content="...", text=null)     ← 思考阶段（千问特有）
ChatResponse #2: AssistantMessage(toolCalls=[create_wrong_question(...)]) ← 模型决定调用工具
ChatResponse #3: AssistantMessage(toolResults=[{id:123, ...}])           ← 工具执行结果（Spring AI 自动回调）
ChatResponse #4: AssistantMessage(text="好的，已为你")                    ← 模型基于工具结果生成文本
ChatResponse #5: AssistantMessage(text="创建错题记录...")                 ← 文本续流
```

实际分块粒度取决于 API 实现：
- `reasoning_content` 在千问中通常**一次性返回**（不是逐字流），但设计上按 delta 处理以兼容未来变化
- `toolCalls` 可能在单个 ChatResponse 中完整返回，也可能分块
- `text` 按 token 逐块流式返回

#### 3.2.2 映射逻辑

```java
@Override
public Flux<AiStreamChunk> streamChat(AiConfig config, List<AiMessage> history,
                                       String userText, Path imagePath, ToolContext toolContext) {
    OpenAiChatModel model = model(config, ...);
    List<Message> messages = buildMessages(history, userText, imagePath);

    long startTime = System.currentTimeMillis();
    boolean[] thinkingEnded = {false};

    return ChatClient.create(model)
        .prompt()
        .messages(messages)
        .tools(aiAssistantTools)
        .toolContext(toolContextMap)
        .stream()
        .chatResponse()
        .flatMap(response -> {
            AssistantMessage output = response.getResults().get(0).getOutput();

            // --- 思考内容 (reasoning_content) ---
            String reasoning = extractReasoning(output);
            if (reasoning != null && !reasoning.isEmpty()) {
                if (!thinkingEnded[0]) {
                    // 首个思考 delta 前发 thinking_start（仅一次）
                    thinkingEnded[0] = true; // 标记已发过 start
                    return Flux.just(
                        new ThinkingStart(),
                        new ThinkingDelta(reasoning)
                    );
                }
                return Flux.just(new ThinkingDelta(reasoning));
            }

            // --- 思考结束 ---
            // 当遇到首个非思考、非工具的文本响应，且思考还没标记结束时
            if (!thinkingEnded[0] && output.getText() != null) {
                thinkingEnded[0] = true; // 标记已结束
                long duration = System.currentTimeMillis() - startTime;
                return Flux.just(new ThinkingEnd(duration));
            }

            // --- 工具调用 ---
            if (output.hasToolCalls()) {
                List<AiStreamChunk> events = new ArrayList<>();
                for (var tc : output.getToolCalls()) {
                    events.add(new ToolCall(tc.name(), tc.arguments()));
                }
                return Flux.fromIterable(events);
            }

            // --- 工具结果 ---
            // Spring AI 同步执行工具后，将结果作为新消息追加到对话中，
            // 并通过一个新的 ChatResponse 返回（output 中含有 tool result 相关信息）
            if (hasToolResults(output)) {
                List<AiStreamChunk> events = new ArrayList<>();
                for (var tr : extractToolResults(output)) {
                    events.add(new ToolResult(tr.name(), tr.success(), tr.result()));
                }
                return Flux.fromIterable(events);
            }

            // --- 文本内容 ---
            String text = output.getText();
            if (text != null && !text.isEmpty()) {
                return Flux.just(new ContentDelta(text));
            }
            return Flux.empty();
        })
        .onErrorMap(ex -> /* 现有错误处理 */);
}
```

**关键实现说明：**

1. **`extractReasoning(output)`**：从 `AssistantMessage` 的 metadata/properties 中提取 `reasoning_content`。若 Spring AI 1.0.9 不透传此字段，则改为在 `OpenAiApi` 层注入自定义 WebClient filter 拦截原始 SSE chunk 提取。实现时优先验证 Spring AI 1.0.9 对千问 reasoning_content 的透传能力，此验证结果决定是否需要兜底方案。

2. **`hasToolResults(output)` / `extractToolResults(output)`**：Spring AI 同步执行工具后，结果可能以以下方式之一出现在 ChatResponse 中：（a）`AssistantMessage` 的 metadata 中包含 `toolResults`；（b）通过对话历史中的 `ToolResponseMessage` 体现。实现时需要先通过日志验证 Spring AI 1.0.9 的具体格式，再编写提取逻辑。

3. **`ThinkingEnd` 时机**：在首次遇到非思考、非工具调用的纯文本响应时发送 `ThinkingEnd`，duration 从流开始时计时。如果没有思考阶段（模型不支持或未开启），则不发送任何 thinking 事件。

4. **`thinking` delta 粒度**：千问的 `reasoning_content` 在流式响应中通常一次性返回整个思考文本（非逐字流），因此 `ThinkingDelta` 通常只有一个。协议仍定义为 `thinking × N` 以兼容未来可能的分块推理场景。

### 3.3 reasoning_content 提取

千问 API 流式响应中的 `reasoning_content` 字段，Spring AI 1.0.9 的透传情况需验证。

- **理想路径**：`AssistantMessage` 的 metadata 或 properties 中包含 `reasoning_content`，直接从 `ChatResponse` 中提取
- **兜底路径**：在 `OpenAiApi` 构造时注入自定义 `WebClient` filter，在低层拦截 SSE chunk，手动解析 `reasoning_content` 并缓存，然后在映射层读取

上层 `AiStreamChunk` 协议不受影响，两种路径对外一致。

### 3.4 千问思考模式配置

在 `OpenAiChatOptions` 中传递 `enable_thinking: true`。若 Spring AI 的 `OpenAiChatOptions` 不支持自定义字段，则通过 request header 注入 `X-DashScope-OssResourceResolve` 或千问特定的自定义参数。

同样需要验证后确定具体方式。

### 3.5 AiAssistantService.streamSend()

```java
public StreamResult streamSend(Long userId, Long conversationId, String content, MultipartFile image) {
    // ... 现有校验、图片存储、历史加载逻辑不变 ...
    
    AiStreamSink sink = new AiStreamSink();  // 收集工具调用结果
    ToolContext toolContext = new ToolContext(toolContextMap(userId, imagePath, sink));
    
    Flux<AiStreamChunk> eventStream = modelClient.streamChat(config, history, content, absoluteImage, toolContext);
    
    return new StreamResult(eventStream, sink.getToolResults());
}

public record StreamResult(Flux<AiStreamChunk> eventStream, List<Object> toolResults) {}
```

### 3.6 AiAssistantController.send() SSE 映射

```java
result.eventStream()
    .map(chunk -> switch (chunk) {
        case AiStreamChunk.ThinkingStart s  -> event("thinking_start", AiStreamEvent.thinkingStart());
        case AiStreamChunk.ThinkingDelta d  -> event("thinking", AiStreamEvent.thinking(d.delta()));
        case AiStreamChunk.ThinkingEnd e    -> event("thinking_end", AiStreamEvent.thinkingEnd(e.durationMs()));
        case AiStreamChunk.ToolCall t       -> event("tool_call", AiStreamEvent.toolCall(t.name(), t.args()));
        case AiStreamChunk.ToolResult r     -> event("tool_result", AiStreamEvent.toolResult(r.name(), r.success(), r.result()));
        case AiStreamChunk.ContentDelta c   -> event("chunk", AiStreamEvent.chunk(c.text()));
        case AiStreamChunk.Error e          -> event("error", AiStreamEvent.error(e.message()));
    })
    .concatWith(/* done 事件不变 */);
```

## 4. 前端改动

### 4.1 AiMessage 类型扩展

`AiMessage` 接口定义在 `frontend/src/api/ai.ts` 中（非自动生成，手写类型）。新增的 `thinking` 和 `toolCalls` 字段为**仅前端使用的运行时状态**，不反映到后端 API contract（后端 `done` 事件返回的 `assistantMessage` 不含这些字段）。前端在 `onDone` 时合并：服务端数据覆盖 `id/content/createdAt`，前端临时状态保留 `thinking/toolCalls`。

```typescript
interface ToolCallState {
  name: string
  args: Record<string, unknown>
  status: 'pending' | 'success' | 'error'
  result?: unknown
  error?: string
}

interface AiMessage {
  id: number
  role: 'USER' | 'ASSISTANT' | 'SYSTEM'
  content: string
  // 以下为前端运行时状态，仅存在于流式过程中和完成后的消息对象上
  thinking?: {
    text: string
    durationMs?: number
    collapsed: boolean
  }
  toolCalls?: ToolCallState[]
  attachmentType?: string
  attachmentPath?: string
  createdAt: string
}
```

### 4.2 streamAiMessage 回调扩展

```typescript
async function streamAiMessage(
  conversationId: number,
  content: string,
  image: File | undefined,
  callbacks: {
    // 原有
    onChunk?: (text: string) => void
    onDone?: (payload: AiStreamEvent) => void
    onError?: (message: string) => void
    // 新增
    onThinkingStart?: () => void
    onThinking?: (delta: string) => void
    onThinkingEnd?: (durationMs: number) => void
    onToolCall?: (name: string, args: Record<string, unknown>) => void
    onToolResult?: (name: string, success: boolean, result?: unknown) => void
  }
)
```

SSE 帧解析逻辑扩展：在 `dispatch()` 函数中根据 `payload.type` 路由到对应回调。

### 4.3 新增组件

#### ThinkingBlock.vue

```
职责：渲染思考过程
Props：thinking?: { text, durationMs, collapsed }
交互：
  - 默认展开，流式过程中自动滚动
  - 完成后显示耗时 "用时 2.3s"
  - 用户可折叠/展开；长文本（>500字）首次自动折叠
  - 折叠偏好存入 localStorage
```

#### ToolCallCard.vue

```
职责：渲染单个工具调用
Props：toolCall: ToolCallState
状态：
  - pending：黄色背景 + 旋转 loading 图标 + 参数列表
  - success：绿色边框 + ✓ + 结果摘要
  - error：红色边框 + ✗ + 错误信息
```

#### MessageContent.vue

```
职责：渲染文本内容
Props：content: string
行为：
  - 流式过程中纯文本追加（避免 Markdown 不完整时渲染异常）
  - done 后做基础 Markdown 渲染（**加粗**、`代码`、列表、换行）
  - 完整 Markdown（代码高亮等）留待后续迭代
```

### 4.4 AiAssistantView.vue 改造

`send()` 函数中的消息构建流程改为：

```typescript
async function send() {
  // ... 现有校验、创建会话逻辑不变 ...

  // 创建占位 assistant 消息（content 初始为空，thinking + toolCalls 初始为空）
  const assistantMessage: AiMessage = {
    id: Date.now() + 1,
    role: 'ASSISTANT',
    content: '',
    createdAt: new Date().toISOString()
  }
  messages.value.push(userMessage, assistantMessage)
  const idx = messages.value.length - 1

  await streamAiMessage(conversationId, content, image, {
    onThinkingStart() {
      messages.value[idx] = { 
        ...messages.value[idx], 
        thinking: { text: '', collapsed: false } 
      }
    },
    onThinking(delta) {
      const msg = messages.value[idx]
      if (msg.thinking) {
        messages.value[idx] = { 
          ...msg, 
          thinking: { ...msg.thinking, text: msg.thinking.text + delta } 
        }
      }
    },
    onThinkingEnd(durationMs) {
      const msg = messages.value[idx]
      if (msg.thinking) {
        messages.value[idx] = { 
          ...msg, 
          thinking: { ...msg.thinking, durationMs } 
        }
      }
    },
    onToolCall(name, args) {
      const msg = messages.value[idx]
      const existing = msg.toolCalls || []
      messages.value[idx] = { 
        ...msg, 
        toolCalls: [...existing, { name, args, status: 'pending' }] 
      }
    },
    onToolResult(name, success, result) {
      const msg = messages.value[idx]
      const updated = (msg.toolCalls || []).map(tc =>
        tc.name === name && tc.status === 'pending'
          ? { ...tc, status: success ? 'success' : 'error', result }
          : tc
      )
      messages.value[idx] = { ...msg, toolCalls: updated }
    },
    onChunk(text) {
      messages.value[idx] = { 
        ...messages.value[idx], 
        content: messages.value[idx].content + text 
      }
    },
    onDone(payload) {
      if (payload.assistantMessage) {
        // 保留前端临时状态（thinking + toolCalls），合并服务端数据
        const old = messages.value[idx]
        messages.value[idx] = { 
          ...payload.assistantMessage, 
          thinking: old.thinking, 
          toolCalls: old.toolCalls 
        }
      }
    }
  })
}
```

## 5. 技术风险

| 风险 | 影响 | 缓解措施 |
|------|------|----------|
| Spring AI 1.0.9 的 `chatResponse()` 不透传 `reasoning_content` | 思考过程无法展示 | 兜底：自定义 WebClient filter 在低层拦截原始 SSE chunk 提取 reasoning_content |
| `chatResponse()` 在工具调用阶段的 chunk 粒度未知（可能一次返回所有 toolCalls，也可能分块） | 事件映射逻辑需调整 | 实现阶段通过日志验证格式；若分块则累加合并 toolCalls |
| 千问 `enable_thinking` 参数在 Spring AI 中无法直接传递 | 思考模式无法开启 | 通过 `OpenAiChatOptions` 自定义字段或 request header 注入 |
| 思考模式可能增加 API 延迟和 token 消耗 | 用户体验取舍 | 思考过程可折叠，默认展开；用户关闭思考模式时回退至无思考模式 |

## 6. 不在本期的范围

- 完整 Markdown 渲染（代码高亮、LaTeX 公式等）—— 本期仅做基础支持
- 工具调用结果的超链接跳转（跳转到错题/计划详情页）
- 工具调用参数的美化展示（如 schema 映照、字段中文翻译）—— 本期直接展示原始 key-value
- 思考折叠偏好同步到后端
- 用户手动"停止生成"按钮
- 消息重试/重新生成

## 7. 测试要点

- 后端：`SpringAiModelClient.streamChat()` 在无工具调用、单工具调用、多工具调用场景下的事件序列正确性
- 后端：`reasoning_content` 提取在千问 API 上的实际表现
- 后端：`chatResponse()` 在有/无图片场景下的行为一致性
- 前端：SSE parser 对新增事件类型的正确路由
- 前端：`ThinkingBlock` 在流式追加、折叠、耗时显示三种状态下的渲染正确性
- 前端：`ToolCallCard` 的 pending → success/error 状态转换
- 前端：流式过程中快速切换会话时，前一会话的消息状态不被污染
- 端到端：完整流程（发送 → 思考 → 工具调用 → 文本 → done）的视觉验证
