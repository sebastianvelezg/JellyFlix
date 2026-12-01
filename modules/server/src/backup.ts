import { existsSync, renameSync, rmSync } from 'node:fs'
import { DatabaseSync } from 'node:sqlite'

/**
 * A consistent copy of the container's database, made while the container runs (copying the file of a running SQLite database can catch it
 * half written). It makes the copy with `VACUUM INTO`, checks that the copy opens and passes SQLite's own integrity check, and only then gives it
 * its name, so a copy that exists is a copy that works. It never overwrites a file.
 *
 *   docker exec jellyflix-modules node --disable-warning=ExperimentalWarning server/src/backup.ts /data/backup.db
 *   docker cp jellyflix-modules:/data/backup.db ./modules-backup.db
 */
export function backupDatabase(source: string, destination: string): void {
  if (!existsSync(source)) throw new Error(`There is no database at ${source}.`)
  if (existsSync(destination)) throw new Error(`${destination} already exists: a backup never overwrites a file (move it away or pick another name).`)
  const partial = `${destination}.partial`
  rmSync(partial, { force: true })
  const db = new DatabaseSync(source)
  try {
    // Quotes in a path would end the string early: the path is a name, never SQL.
    if (partial.includes("'")) throw new Error('The path of the backup cannot contain a quote.')
    db.exec(`VACUUM INTO '${partial}'`)
  } finally {
    db.close()
  }
  const copy = new DatabaseSync(partial, { readOnly: true })
  try {
    const row = copy.prepare('PRAGMA integrity_check').get() as { integrity_check?: string } | undefined
    if (row?.integrity_check !== 'ok') throw new Error(`The copy did not pass SQLite's integrity check (${String(row?.integrity_check)}); it was not kept.`)
  } catch (e) {
    copy.close()
    rmSync(partial, { force: true })
    throw e
  }
  copy.close()
  renameSync(partial, destination)
}

if (process.argv[1]?.endsWith('backup.ts')) {
  const destination = process.argv[2]
  const source = process.argv[3] ?? process.env.JELLYFLIX_DB ?? '/data/modules.db'
  if (!destination) {
    console.error('Usage: node server/src/backup.ts <where to write the copy> [database]')
    process.exit(2)
  }
  try {
    backupDatabase(source, destination)
    console.log(`The copy is at ${destination}`)
  } catch (e) {
    console.error(e instanceof Error ? e.message : String(e))
    process.exit(1)
  }
}
