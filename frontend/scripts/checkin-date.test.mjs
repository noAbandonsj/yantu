import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import ts from 'typescript'

const source = await readFile(new URL('../src/utils/date.ts', import.meta.url), 'utf8')
const { outputText } = ts.transpileModule(source, {
  compilerOptions: {
    module: ts.ModuleKind.ES2022,
    target: ts.ScriptTarget.ES2022
  }
})

const moduleUrl = `data:text/javascript;base64,${Buffer.from(outputText).toString('base64')}`
const { formatAppDate } = await import(moduleUrl)

assert.equal(formatAppDate(new Date('2026-06-27T15:59:00.000Z')), '2026-06-27')
assert.equal(formatAppDate(new Date('2026-06-27T16:00:00.000Z')), '2026-06-28')
assert.equal(formatAppDate(new Date('2026-06-27T16:30:00.000Z')), '2026-06-28')
