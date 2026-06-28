<template>
  <PageHeader title="AI 助手" subtitle="用自然语言创建计划，识别题目并整理错题" />

  <div class="assistant-shell">
    <aside class="conversation-panel">
      <div class="conversation-panel__head">
        <span class="panel-title">会话</span>
        <el-button :icon="Plus" circle @click="newConversation" />
      </div>
      <el-scrollbar class="conversation-list">
        <button
          v-for="item in conversations"
          :key="item.id"
          class="conversation-item"
          :class="{ 'conversation-item--active': item.id === activeConversationId }"
          @click="selectConversation(item.id)"
        >
          <span class="conversation-item__title">{{ item.title }}</span>
          <span class="conversation-item__time">{{ item.updatedAt?.slice(0, 10) }}</span>
        </button>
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
            <div class="message-content">{{ message.content }}</div>
            <div v-if="message.attachmentPath" class="message-attachment">
              <el-icon><Picture /></el-icon>
              <span>图片已上传</span>
            </div>
          </div>

          <div v-if="draftCards[message.id]?.length" class="structured-list">
            <div v-for="card in draftCards[message.id]" :key="card.localId" class="structured-panel">
              <template v-if="card.type === 'PLAN_DRAFT'">
                <div v-if="card.advice" class="structured-advice">{{ card.advice }}</div>
                <div v-for="(plan, index) in card.plans" :key="index" class="draft-grid draft-grid--plan">
                  <el-input v-model="plan.title" placeholder="标题" />
                  <el-input v-model="plan.subject" placeholder="科目" />
                  <el-input-number v-model="plan.dailyTargetMinutes" :min="1" :max="1440" controls-position="right" />
                  <el-input v-model="plan.remark" placeholder="备注" />
                </div>
                <el-button type="primary" :loading="savingCardId === card.localId" @click="savePlanCard(message.id, card)">
                  保存计划
                </el-button>
              </template>

              <template v-else>
                <div class="draft-grid draft-grid--wrong">
                  <el-input v-model="card.question.subject" placeholder="科目" />
                  <el-input v-model="card.question.title" placeholder="标题" />
                  <el-select v-model="card.question.difficulty" placeholder="难度">
                    <el-option label="简单" value="EASY" />
                    <el-option label="中等" value="MEDIUM" />
                    <el-option label="困难" value="HARD" />
                  </el-select>
                  <el-input v-model="card.question.content" type="textarea" :rows="3" placeholder="题干" />
                  <el-input v-model="card.question.answer" type="textarea" :rows="2" placeholder="答案" />
                  <el-input v-model="card.question.analysis" type="textarea" :rows="2" placeholder="解析" />
                </div>
                <el-button type="primary" :loading="savingCardId === card.localId" @click="saveWrongCard(message.id, card)">
                  保存错题
                </el-button>
              </template>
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
            accept=".jpg,.jpeg,.png,.webp"
            :on-change="onImageSelected"
          >
            <el-button :icon="Upload" circle />
          </el-upload>
          <el-input
            v-model="draft"
            type="textarea"
            :rows="2"
            maxlength="1000"
            show-word-limit
            resize="none"
            @keydown.ctrl.enter.prevent="send"
          />
          <el-button type="primary" :icon="Position" :loading="sending" @click="send">发送</el-button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, type UploadFile } from 'element-plus'
import { Close, Picture, Plus, Position, Upload } from '@element-plus/icons-vue'
import PageHeader from '../../components/PageHeader.vue'
import {
  createAiConversation,
  listAiConversations,
  listAiMessages,
  saveAiPlanDraft,
  saveAiWrongQuestionDraft,
  sendAiMessage,
  type AiConversation,
  type AiMessage,
  type AiStructuredCard
} from '../../api/ai'

interface EditablePlan {
  title: string
  subject: string
  dailyTargetMinutes: number
  remark?: string
}

interface EditableQuestion {
  subject: string
  title: string
  content?: string
  answer?: string
  analysis?: string
  difficulty: string
}

type EditableCard =
  | { localId: string; type: 'PLAN_DRAFT'; advice?: string; plans: EditablePlan[] }
  | { localId: string; type: 'WRONG_QUESTION_DRAFT'; question: EditableQuestion }

const conversations = ref<AiConversation[]>([])
const messages = ref<AiMessage[]>([])
const activeConversationId = ref<number | null>(null)
const loadingConversations = ref(false)
const loadingMessages = ref(false)
const sending = ref(false)
const savingCardId = ref('')
const draft = ref('')
const selectedImage = ref<File | null>(null)
const draftCards = reactive<Record<number, EditableCard[]>>({})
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
  activeConversationId.value = id
  loadingMessages.value = true
  try {
    messages.value = await listAiMessages(id)
    rebuildCards()
    await scrollToBottom()
  } catch {
    ElMessage.error('加载AI消息失败')
  } finally {
    loadingMessages.value = false
  }
}

async function send() {
  if (!draft.value.trim() && !selectedImage.value) {
    ElMessage.warning('请输入内容或上传图片')
    return
  }
  if (!activeConversationId.value) await newConversation()
  if (!activeConversationId.value) return
  sending.value = true
  try {
    await sendAiMessage(activeConversationId.value, draft.value.trim(), selectedImage.value || undefined)
    draft.value = ''
    selectedImage.value = null
    await selectConversation(activeConversationId.value)
    await loadConversations()
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'AI消息发送失败'
    ElMessage.error(message)
  } finally {
    sending.value = false
  }
}

function onImageSelected(uploadFile: UploadFile) {
  selectedImage.value = uploadFile.raw || null
}

function rebuildCards() {
  for (const key of Object.keys(draftCards)) delete draftCards[Number(key)]
  for (const message of messages.value) {
    if (!message.structuredPayload || message.structuredType === 'NONE') continue
    try {
      const payload = JSON.parse(message.structuredPayload)
      draftCards[message.id] = toEditableCards([{ type: message.structuredType as AiStructuredCard['type'], payload, missingFields: [] }])
    } catch {
      draftCards[message.id] = []
    }
  }
}

function toEditableCards(cards: AiStructuredCard[]): EditableCard[] {
  return cards.map((card, index) => {
    const payload = card.payload as Record<string, unknown>
    if (card.type === 'PLAN_DRAFT') {
      return {
        localId: `${card.type}-${index}-${Date.now()}`,
        type: 'PLAN_DRAFT',
        advice: String(payload.advice || ''),
        plans: normalizePlans(payload.plans)
      }
    }
    return {
      localId: `${card.type}-${index}-${Date.now()}`,
      type: 'WRONG_QUESTION_DRAFT',
      question: normalizeQuestion(payload.question)
    }
  })
}

function normalizePlans(value: unknown): EditablePlan[] {
  if (!Array.isArray(value)) return []
  return value.map((raw) => {
    const item = raw as Partial<EditablePlan>
    return {
      title: item.title || '',
      subject: item.subject || '',
      dailyTargetMinutes: Number(item.dailyTargetMinutes || 25),
      remark: item.remark || ''
    }
  })
}

function normalizeQuestion(value: unknown): EditableQuestion {
  const item = (value || {}) as Partial<EditableQuestion>
  return {
    subject: item.subject || '',
    title: item.title || '',
    content: item.content || '',
    answer: item.answer || '',
    analysis: item.analysis || '',
    difficulty: item.difficulty || 'MEDIUM'
  }
}

async function savePlanCard(messageId: number, card: EditableCard) {
  if (card.type !== 'PLAN_DRAFT' || !activeConversationId.value) return
  savingCardId.value = card.localId
  try {
    await saveAiPlanDraft({
      conversationId: activeConversationId.value,
      assistantMessageId: messageId,
      plans: card.plans
    })
    ElMessage.success('学习计划已保存')
  } catch {
    ElMessage.error('保存学习计划失败')
  } finally {
    savingCardId.value = ''
  }
}

async function saveWrongCard(messageId: number, card: EditableCard) {
  if (card.type !== 'WRONG_QUESTION_DRAFT' || !activeConversationId.value) return
  savingCardId.value = card.localId
  try {
    await saveAiWrongQuestionDraft({
      conversationId: activeConversationId.value,
      assistantMessageId: messageId,
      ...card.question
    })
    ElMessage.success('错题已保存')
  } catch {
    ElMessage.error('保存错题失败')
  } finally {
    savingCardId.value = ''
  }
}

function roleText(role: AiMessage['role']) {
  if (role === 'ASSISTANT') return 'AI'
  if (role === 'SYSTEM') return '系统'
  return '我'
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
  min-height: calc(100vh - 140px);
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
}
.conversation-item--active {
  background: var(--surface-2);
  color: var(--ink);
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
.chat-panel {
  display: grid;
  grid-template-rows: minmax(0, 1fr) auto;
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
.structured-list {
  width: min(760px, 100%);
}
.structured-panel {
  border: 1px solid var(--line);
  background: var(--paper);
  padding: 14px;
  margin-bottom: 10px;
}
.structured-advice {
  color: var(--ink-soft);
  line-height: 1.6;
  margin-bottom: 12px;
}
.draft-grid {
  display: grid;
  gap: 10px;
  margin-bottom: 12px;
}
.draft-grid--plan {
  grid-template-columns: minmax(120px, 1.4fr) minmax(90px, 1fr) 150px minmax(140px, 1.4fr);
}
.draft-grid--wrong {
  grid-template-columns: minmax(100px, 1fr) minmax(160px, 1.5fr) 120px;
}
.draft-grid--wrong :deep(.el-textarea) {
  grid-column: 1 / -1;
}
.composer {
  border-top: 1px solid var(--line);
  padding: 12px;
  background: var(--paper);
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
  }
  .conversation-panel {
    min-height: 220px;
  }
  .draft-grid--plan,
  .draft-grid--wrong {
    grid-template-columns: 1fr;
  }
}
</style>
