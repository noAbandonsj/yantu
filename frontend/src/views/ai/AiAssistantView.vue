<template>
  <PageHeader title="AI 助手" subtitle="用自然语言创建计划，识别题目并整理错题" />

  <div class="assistant-shell">
    <aside class="conversation-panel">
      <div class="conversation-panel__head">
        <span class="panel-title">会话</span>
        <el-button :icon="Plus" circle @click="newConversation" />
      </div>
      <el-scrollbar class="conversation-list">
        <div
          v-for="item in conversations"
          :key="item.id"
          class="conversation-item"
          :class="{ 'conversation-item--active': item.id === activeConversationId }"
          role="button"
          tabindex="0"
          @click="selectConversation(item.id)"
          @keydown.enter.prevent="selectConversation(item.id)"
          @keydown.space.prevent="selectConversation(item.id)"
        >
          <span class="conversation-item__meta">
            <span class="conversation-item__title">{{ item.title }}</span>
            <span class="conversation-item__time">{{ item.updatedAt?.slice(0, 10) }}</span>
          </span>
          <el-tooltip content="删除会话" placement="top">
            <el-button
              class="conversation-item__delete"
              :icon="Delete"
              circle
              text
              :loading="deletingId === item.id"
              :disabled="sending || deletingId === item.id"
              @click.stop="confirmDeleteConversation(item)"
            />
          </el-tooltip>
        </div>
        <el-empty v-if="!loadingConversations && conversations.length === 0" description="暂无会话" />
      </el-scrollbar>
    </aside>

    <section class="chat-panel">
      <el-scrollbar ref="messageScroll" class="message-list">
        <div v-if="messages.length === 0 && !loadingMessages" class="empty-chat">
          <el-empty description="新建会话后开始输入" />
        </div>
        <div
          v-for="message in messages"
          :key="message.id"
          class="message-row"
          :class="`message-row--${message.role.toLowerCase()}`"
        >
          <div class="message-bubble">
            <div class="message-role">{{ roleText(message.role) }}</div>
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
            <div v-if="message.attachmentPath" class="message-attachment">
              <el-icon><Picture /></el-icon>
              <span>图片已上传</span>
            </div>
          </div>
        </div>
      </el-scrollbar>

      <div class="composer">
        <div v-if="selectedImage" class="composer-file">
          <span>{{ selectedImage.name }}</span>
          <el-button text :icon="Close" @click="selectedImage = null" />
        </div>
        <div class="composer-row">
          <el-upload
            :auto-upload="false"
            :show-file-list="false"
            :disabled="sending"
            accept=".jpg,.jpeg,.png,.webp"
            :on-change="onImageSelected"
          >
            <el-button :icon="Upload" circle :disabled="sending" />
          </el-upload>
          <el-input
            v-model="draft"
            type="textarea"
            :rows="2"
            maxlength="1000"
            show-word-limit
            resize="none"
            :disabled="sending"
            @keydown.enter.exact.prevent="sendByEnter"
          />
          <el-button type="primary" :icon="Position" :loading="sending" :disabled="sending" @click="send">发送</el-button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox, type UploadFile } from 'element-plus'
import { Close, Delete, Picture, Plus, Position, Upload } from '@element-plus/icons-vue'
import PageHeader from '../../components/PageHeader.vue'
import ThinkingBlock from '../../components/ThinkingBlock.vue'
import ToolCallCard from '../../components/ToolCallCard.vue'
import MessageContent from '../../components/MessageContent.vue'
import {
  createAiConversation,
  deleteAiConversation,
  listAiConversations,
  listAiMessages,
  streamAiMessage,
  type AiConversation,
  type AiMessage,
  type ToolCallState
} from '../../api/ai'

const conversations = ref<AiConversation[]>([])
const messages = ref<AiMessage[]>([])
const activeConversationId = ref<number | null>(null)
const loadingConversations = ref(false)
const loadingMessages = ref(false)
const sending = ref(false)
const deletingId = ref<number | null>(null)
const draft = ref('')
const selectedImage = ref<File | null>(null)
const messageScroll = ref()

onMounted(async () => {
  await loadConversations()
  if (conversations.value.length > 0) await selectConversation(conversations.value[0].id)
})

async function loadConversations() {
  loadingConversations.value = true
  try {
    conversations.value = await listAiConversations()
  } catch {
    ElMessage.error('加载AI会话失败')
  } finally {
    loadingConversations.value = false
  }
}

async function newConversation() {
  const conversation = await createAiConversation('新的 AI 会话')
  conversations.value.unshift(conversation)
  await selectConversation(conversation.id)
}

async function selectConversation(id: number) {
  if (deletingId.value === id) return
  activeConversationId.value = id
  loadingMessages.value = true
  try {
    messages.value = await listAiMessages(id)
    await scrollToBottom()
  } catch {
    ElMessage.error('加载AI消息失败')
  } finally {
    loadingMessages.value = false
  }
}

async function send() {
  if (sending.value) return
  const content = draft.value.trim()
  const image = selectedImage.value || undefined
  if (!content && !image) {
    ElMessage.warning('请输入内容或上传图片')
    return
  }
  if (!activeConversationId.value) await newConversation()
  if (!activeConversationId.value) return

  const conversationId = activeConversationId.value
  const userMessage: AiMessage = {
    id: Date.now(),
    role: 'USER',
    content,
    attachmentType: image ? 'IMAGE' : undefined,
    attachmentPath: image ? image.name : undefined,
    createdAt: new Date().toISOString()
  }
  const assistantMessage: AiMessage = {
    id: Date.now() + 1,
    role: 'ASSISTANT',
    content: '',
    createdAt: new Date().toISOString()
  }

  messages.value.push(userMessage, assistantMessage)
  const assistantIndex = messages.value.length - 1
  draft.value = ''
  selectedImage.value = null
  await scrollToBottom()

  sending.value = true
  try {
    await streamAiMessage(conversationId, content, image, {
      onThinkingStart() {
        const msg = messages.value[assistantIndex]
        if (msg) {
          messages.value[assistantIndex] = { ...msg, thinking: { text: '', collapsed: false } }
        }
      },
      onThinking(delta) {
        const msg = messages.value[assistantIndex]
        if (msg?.thinking) {
          messages.value[assistantIndex] = {
            ...msg,
            thinking: { ...msg.thinking, text: msg.thinking.text + delta }
          }
        }
        void scrollToBottom()
      },
      onThinkingEnd(durationMs) {
        const msg = messages.value[assistantIndex]
        if (msg?.thinking) {
          messages.value[assistantIndex] = {
            ...msg,
            thinking: { ...msg.thinking, durationMs }
          }
        }
      },
      onToolCall(name, args) {
        const msg = messages.value[assistantIndex]
        if (msg) {
          const existing = msg.toolCalls || []
          const call: ToolCallState = { name, args, status: 'pending' }
          messages.value[assistantIndex] = {
            ...msg,
            toolCalls: [...existing, call]
          }
        }
      },
      onToolResult(name, success, result) {
        const msg = messages.value[assistantIndex]
        if (msg?.toolCalls) {
          const updated: ToolCallState[] = msg.toolCalls.map(tc =>
            tc.name === name && tc.status === 'pending'
              ? { ...tc, status: success ? 'success' : 'error', result }
              : tc
          )
          messages.value[assistantIndex] = { ...msg, toolCalls: updated }
        }
      },
      onChunk(text) {
        const current = messages.value[assistantIndex]
        if (current) {
          messages.value[assistantIndex] = { ...current, content: current.content + text }
        }
        void scrollToBottom()
      },
      onDone(payload) {
        if (payload.assistantMessage) {
          const old = messages.value[assistantIndex]
          messages.value[assistantIndex] = {
            ...payload.assistantMessage,
            thinking: old?.thinking,
            toolCalls: applyToolResults(old?.toolCalls, payload.toolResults || [])
          }
        }
      }
    })
    await loadConversations()
  } catch (err: unknown) {
    messages.value = messages.value.filter((message) => message !== assistantMessage)
    const message = err instanceof Error ? err.message : 'AI消息发送失败'
    ElMessage.error(message)
  } finally {
    sending.value = false
  }
}

function sendByEnter(event: KeyboardEvent) {
  if (event.isComposing) return
  void send()
}

async function confirmDeleteConversation(item: AiConversation) {
  if (sending.value || deletingId.value !== null) return
  const confirmed = await ElMessageBox.confirm(
    `确定删除「${item.title}」吗？删除后会清空该会话的全部消息。`,
    '删除会话',
    {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      confirmButtonClass: 'el-button--danger'
    }
  ).then(() => true).catch(() => false)
  if (!confirmed) return

  deletingId.value = item.id
  try {
    await deleteAiConversation(item.id)
    conversations.value = conversations.value.filter((conversation) => conversation.id !== item.id)
    if (activeConversationId.value === item.id) {
      const nextConversation = conversations.value[0]
      if (nextConversation) {
        await selectConversation(nextConversation.id)
      } else {
        activeConversationId.value = null
        messages.value = []
      }
    }
    ElMessage.success('会话已删除')
  } catch {
    ElMessage.error('删除AI会话失败')
  } finally {
    deletingId.value = null
  }
}

function onImageSelected(uploadFile: UploadFile) {
  selectedImage.value = uploadFile.raw || null
}

function roleText(role: AiMessage['role']) {
  if (role === 'ASSISTANT') return 'AI'
  if (role === 'SYSTEM') return '系统'
  return '我'
}

function applyToolResults(toolCalls: ToolCallState[] | undefined, results: unknown[]) {
  if (!toolCalls?.length) return toolCalls
  let resultIndex = 0
  return toolCalls.map((toolCall) => {
    if (toolCall.status !== 'pending' || resultIndex >= results.length) {
      return toolCall
    }
    const result = results[resultIndex]
    resultIndex += 1
    return { ...toolCall, status: 'success' as const, result }
  })
}

async function scrollToBottom() {
  await nextTick()
  const wrap = messageScroll.value?.wrapRef as HTMLElement | undefined
  if (wrap) wrap.scrollTop = wrap.scrollHeight
}
</script>

<style scoped>
.assistant-shell {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  gap: 16px;
  height: calc(100vh - 156px);
  min-height: 520px;
}
.conversation-panel,
.chat-panel {
  border: 1px solid var(--line);
  background: var(--surface);
  min-height: 0;
}
.conversation-panel {
  display: flex;
  flex-direction: column;
}
.conversation-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  padding: 0 14px;
  border-bottom: 1px solid var(--line);
}
.panel-title {
  font-weight: 600;
  color: var(--ink);
}
.conversation-list {
  flex: 1;
}
.conversation-item {
  width: 100%;
  min-height: 58px;
  border: 0;
  border-bottom: 1px solid var(--line);
  background: transparent;
  color: var(--ink-soft);
  text-align: left;
  padding: 10px 14px;
  cursor: pointer;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 32px;
  align-items: center;
  gap: 8px;
}
.conversation-item--active {
  background: var(--surface-2);
  color: var(--ink);
}
.conversation-item:hover,
.conversation-item:focus-visible {
  background: var(--surface-2);
}
.conversation-item:focus-visible {
  outline: 2px solid var(--cinnabar);
  outline-offset: -2px;
}
.conversation-item__meta {
  min-width: 0;
}
.conversation-item__title,
.conversation-item__time {
  display: block;
}
.conversation-item__title {
  font-size: var(--fs-sm);
  font-weight: 600;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.conversation-item__time {
  margin-top: 4px;
  font-size: var(--fs-xs);
  color: var(--ink-faint);
}
.conversation-item__delete {
  color: var(--ink-faint) !important;
}
.conversation-item__delete:hover {
  color: var(--danger) !important;
}
.chat-panel {
  display: grid;
  grid-template-rows: minmax(0, 1fr) auto;
  overflow: hidden;
}
.message-list {
  min-height: 0;
  padding: 18px;
}
.message-row {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 18px;
}
.message-row--user {
  align-items: flex-end;
}
.message-row--assistant,
.message-row--system {
  align-items: flex-start;
}
.message-bubble {
  max-width: min(720px, 82%);
  border: 1px solid var(--line);
  background: var(--paper);
  padding: 12px 14px;
}
.message-row--user .message-bubble {
  background: var(--surface-2);
}
.message-role {
  font-size: var(--fs-xs);
  color: var(--ink-faint);
  margin-bottom: 6px;
}
.message-content {
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--ink);
  line-height: 1.65;
}
.message-attachment {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
  font-size: var(--fs-xs);
  color: var(--ink-faint);
}
.composer {
  border-top: 1px solid var(--line);
  padding: 12px;
  background: var(--paper);
  position: sticky;
  bottom: 0;
  z-index: 2;
}
.composer-row {
  display: grid;
  grid-template-columns: 40px minmax(0, 1fr) 88px;
  gap: 10px;
  align-items: center;
}
.composer-file {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  font-size: var(--fs-xs);
  color: var(--ink-soft);
}
.empty-chat {
  height: 100%;
  display: grid;
  place-items: center;
}
@media (max-width: 900px) {
  .assistant-shell {
    grid-template-columns: 1fr;
    height: auto;
    min-height: calc(100vh - 132px);
  }
  .conversation-panel {
    min-height: 220px;
  }
  .chat-panel {
    min-height: 520px;
  }
}
</style>
