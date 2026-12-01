// Checks that the version of the web app, of the TV app, of the web lockfile and of the newest entry of the changelog are the same one
// (web and TV are released together). With a tag as the first argument (for example `v2.1.0`), the tag has to be that version too.
// The modules container has a number of its own and is not part of this.
//
//   node tools/check-version.mjs [tag]
import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

const root = fileURLToPath(new URL('../', import.meta.url))
const read = (path) => readFileSync(root + path, 'utf8')

/** The versions found, by where they live. Exported so the check itself can be tested. */
export function versionsOf({ webPackage, webLock, gradle, changelog }) {
  const found = {}
  found['web/package.json'] = JSON.parse(webPackage).version
  const lock = JSON.parse(webLock)
  found['web/package-lock.json'] = lock.version
  found['web/package-lock.json (packages)'] = lock.packages?.['']?.version
  found['tv/app/build.gradle.kts'] = /versionName\s*=\s*"([^"]+)"/.exec(gradle)?.[1]
  // The newest released entry: the first "## [x.y.z]" that is not "Unreleased".
  found['CHANGELOG.md'] = /^## \[(\d+\.\d+\.\d+[^\]]*)\]/m.exec(changelog)?.[1]
  return found
}

/** The problems with a set of versions (empty when all is well). `tag` is optional ("v2.1.0"). */
export function problemsWith(found, tag) {
  const problems = []
  const wanted = found['web/package.json']
  for (const [where, version] of Object.entries(found)) {
    if (!version) problems.push(`${where}: no version found`)
    else if (version !== wanted) problems.push(`${where} says ${version}, but web/package.json says ${wanted}`)
  }
  if (tag && tag.replace(/^v/, '') !== wanted) problems.push(`the tag ${tag} is not version ${wanted}`)
  return problems
}

if (process.argv[1]?.endsWith('check-version.mjs')) {
  const found = versionsOf({
    webPackage: read('web/package.json'),
    webLock: read('web/package-lock.json'),
    gradle: read('tv/app/build.gradle.kts'),
    changelog: read('CHANGELOG.md'),
  })
  const problems = problemsWith(found, process.argv[2])
  if (problems.length > 0) {
    console.error('The version is not the same everywhere:\n- ' + problems.join('\n- '))
    process.exit(1)
  }
  console.log(`version ${found['web/package.json']}: web, TV and changelog agree`)
}
