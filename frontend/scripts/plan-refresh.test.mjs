import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'

const source = await readFile(new URL('../src/views/plan/PlanListView.vue', import.meta.url), 'utf8')

assert.match(source, /import \{ ref, reactive, onMounted, onUnmounted \} from 'vue'/)
assert.match(source, /import \{ formatAppDate \} from '..\/..\/utils\/date'/)
assert.match(source, /const currentAppDate = ref\(formatAppDate\(\)\)/)
assert.match(source, /window\.setInterval\(refreshIfDateChanged, 60_000\)/)
assert.match(source, /window\.addEventListener\('focus', refreshIfDateChanged\)/)
assert.match(source, /document\.addEventListener\('visibilitychange', refreshWhenVisible\)/)
assert.match(source, /window\.clearInterval\(dateRefreshTimer\)/)
assert.match(source, /void load\(\)/)
