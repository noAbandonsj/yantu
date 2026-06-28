<template>
  <div class="page">
    <PageHeader title="AI 配置" subtitle="配置全站统一使用的模型服务" />

    <section class="config-panel" v-loading="loading">
      <el-form label-position="top">
        <div class="config-grid">
          <el-form-item label="服务状态">
            <div class="switch-line">
              <el-switch v-model="form.enabled" />
              <el-tag :type="form.enabled ? 'success' : 'info'">{{ form.enabled ? '已启用' : '未启用' }}</el-tag>
            </div>
          </el-form-item>
          <el-form-item label="供应商">
            <el-select v-model="form.provider">
              <el-option label="OpenAI Compatible" value="OPENAI_COMPATIBLE" />
            </el-select>
          </el-form-item>
          <el-form-item label="Base URL">
            <el-input v-model="form.baseUrl" placeholder="https://api.openai.com/v1" maxlength="255" />
          </el-form-item>
          <el-form-item label="API Key">
            <el-input v-model="form.apiKey" type="password" show-password placeholder="留空则保留当前密钥" />
            <div v-if="form.apiKeyMask" class="field-hint">当前密钥：{{ form.apiKeyMask }}</div>
          </el-form-item>
          <el-form-item label="文本模型">
            <el-input v-model="form.textModel" placeholder="gpt-4.1-mini" maxlength="100" />
          </el-form-item>
          <el-form-item label="视觉模型">
            <el-input v-model="form.visionModel" placeholder="gpt-4.1-mini" maxlength="100" />
          </el-form-item>
          <el-form-item label="请求超时">
            <div class="number-line">
              <el-input-number v-model="form.timeoutSeconds" :min="5" :max="180" controls-position="right" />
              <span>秒</span>
            </div>
          </el-form-item>
          <el-form-item label="图片上限">
            <div class="number-line">
              <el-input-number v-model="form.maxImageSizeMb" :min="1" :max="20" controls-position="right" />
              <span>MB</span>
            </div>
          </el-form-item>
        </div>
      </el-form>

      <div class="actions">
        <el-button :loading="testing" :disabled="!form.enabled" @click="testConnection">
          <el-icon><Connection /></el-icon>
          <span>测试连接</span>
        </el-button>
        <el-button type="primary" :loading="saving" @click="save">
          <el-icon><DocumentChecked /></el-icon>
          <span>保存配置</span>
        </el-button>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Connection, DocumentChecked } from '@element-plus/icons-vue'
import PageHeader from '../../components/PageHeader.vue'
import {
  getAdminAiConfig,
  saveAdminAiConfig,
  testAdminAiConfig,
  type AiConfig
} from '../../api/ai'

type AiConfigForm = AiConfig & { apiKey: string }

const loading = ref(false)
const saving = ref(false)
const testing = ref(false)
const form = reactive<AiConfigForm>({
  enabled: false,
  provider: 'OPENAI_COMPATIBLE',
  baseUrl: '',
  apiKeyMask: '',
  apiKey: '',
  textModel: '',
  visionModel: '',
  timeoutSeconds: 60,
  maxImageSizeMb: 5
})

function sync(data: AiConfig) {
  Object.assign(form, {
    ...data,
    apiKey: '',
    timeoutSeconds: data.timeoutSeconds || 60,
    maxImageSizeMb: data.maxImageSizeMb || 5
  })
}

async function load() {
  loading.value = true
  try {
    sync(await getAdminAiConfig())
  } catch {
    ElMessage.error('加载AI配置失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    const payload = {
      enabled: form.enabled,
      provider: form.provider,
      baseUrl: form.baseUrl,
      apiKey: form.apiKey || undefined,
      apiKeyMask: form.apiKeyMask,
      textModel: form.textModel,
      visionModel: form.visionModel,
      timeoutSeconds: form.timeoutSeconds,
      maxImageSizeMb: form.maxImageSizeMb
    }
    sync(await saveAdminAiConfig(payload))
    ElMessage.success('AI配置已保存')
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '保存AI配置失败'
    ElMessage.error(message)
  } finally {
    saving.value = false
  }
}

async function testConnection() {
  testing.value = true
  try {
    await testAdminAiConfig()
    ElMessage.success('AI连接正常')
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || 'AI连接失败'
    ElMessage.error(message)
  } finally {
    testing.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  max-width: 980px;
}
.config-panel {
  border: 1px solid var(--line);
  background: var(--paper);
  padding: 22px;
}
.config-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 4px 18px;
}
.switch-line,
.number-line {
  display: inline-flex;
  align-items: center;
  gap: 12px;
}
.field-hint {
  margin-top: 6px;
  color: var(--ink-faint);
  font-size: var(--fs-xs);
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}
@media (max-width: 720px) {
  .config-grid {
    grid-template-columns: 1fr;
  }
  .actions {
    justify-content: stretch;
  }
  .actions :deep(.el-button) {
    flex: 1;
  }
}
</style>
