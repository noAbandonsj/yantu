import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'

const viewSource = await readFile(new URL('../src/views/ai/AiAssistantView.vue', import.meta.url), 'utf8')
const apiSource = await readFile(new URL('../src/api/ai.ts', import.meta.url), 'utf8')

assert.match(apiSource, /export const deleteAiConversation = \(id: number\) =>/)
assert.match(apiSource, /http\.delete<unknown, ApiResponse<null>>\(`\/ai\/conversations\/\$\{id\}`\)/)

assert.match(viewSource, /deleteAiConversation/)
assert.match(viewSource, /@click\.stop="confirmDeleteConversation\(item\)"/)
assert.match(viewSource, /@keydown\.enter\.exact\.prevent="sendByEnter"/)
assert.match(viewSource, /:disabled="sending || deletingId === item\.id"/)
assert.match(viewSource, /position: sticky;/)
assert.match(viewSource, /bottom: 0;/)
