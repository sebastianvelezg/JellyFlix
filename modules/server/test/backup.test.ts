import assert from 'node:assert/strict'
import { existsSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { after, before, test } from 'node:test'
import { DatabaseSync } from 'node:sqlite'
import { backupDatabase } from '../src/backup.ts'

let dir: string
/** The databases the tests keep open, as a running container does; closed at the end so the folder can go. */
const held: DatabaseSync[] = []
before(() => {
  dir = mkdtempSync(join(tmpdir(), 'jellyflix-backup-'))
})
after(() => {
  for (const db of held) db.close()
  rmSync(dir, { recursive: true, force: true })
})

function makeDb(path: string, rows: number): void {
  const db = new DatabaseSync(path)
  db.exec('PRAGMA journal_mode = WAL')
  db.exec('CREATE TABLE channels (id INTEGER PRIMARY KEY, name TEXT)')
  for (let i = 0; i < rows; i += 1) db.prepare('INSERT INTO channels (name) VALUES (?)').run(`channel ${i}`)
  // Left open on purpose: a running container holds the file open.
  held.push(db)
}

test('a copy of a database that is open and in use has all its rows and passes the check', () => {
  const source = join(dir, 'live.db')
  makeDb(source, 25)
  const target = join(dir, 'copy.db')
  backupDatabase(source, target)
  assert.equal(existsSync(`${target}.partial`), false)
  const copy = new DatabaseSync(target, { readOnly: true })
  assert.equal((copy.prepare('SELECT COUNT(*) AS n FROM channels').get() as { n: number }).n, 25)
  copy.close()
})

test('it never overwrites a file', () => {
  const source = join(dir, 'a.db')
  makeDb(source, 1)
  const target = join(dir, 'taken.db')
  writeFileSync(target, 'precious')
  assert.throws(() => backupDatabase(source, target), /already exists/)
})

test('a database that is not there is said so, and nothing is left behind', () => {
  const target = join(dir, 'never.db')
  assert.throws(() => backupDatabase(join(dir, 'missing.db'), target), /no database/)
  assert.equal(existsSync(target), false)
})

test('a path with a quote is refused instead of being read as SQL', () => {
  const source = join(dir, 'b.db')
  makeDb(source, 1)
  assert.throws(() => backupDatabase(source, join(dir, "x'; DROP TABLE channels; --.db")), /quote/)
  const db = new DatabaseSync(source, { readOnly: true })
  assert.equal((db.prepare('SELECT COUNT(*) AS n FROM channels').get() as { n: number }).n, 1)
  db.close()
})
