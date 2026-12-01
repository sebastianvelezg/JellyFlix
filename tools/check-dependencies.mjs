// Checks what the web app ships, from its lockfile: every production dependency has a licence that the MIT licence of this project can carry,
// none runs a script when it is installed, and the two safeguards (`ignore-scripts` in web/.npmrc, and the stand-ins for the packages that are
// replaced at build time) are in place. What was reviewed by a person is in tools/dependency-review.json.
//
//   node tools/check-dependencies.mjs
//
// It exists because the audit of 2.0 found a GPL-3.0 package and an install script that downloaded data from the internet, both brought in by
// ONE new dependency: nobody looks at the dependencies of a dependency unless something makes them.
import { existsSync, readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

const root = fileURLToPath(new URL('../', import.meta.url))

/** The name of the package an entry of the lockfile is ("node_modules/a/node_modules/@b/c" is "@b/c"). */
export function nameOf(path) {
  const i = path.lastIndexOf('node_modules/')
  return i < 0 ? path : path.slice(i + 'node_modules/'.length)
}

/** The production packages of a lockfile: everything that is not only needed to build and test. */
export function productionPackages(lock) {
  return Object.entries(lock.packages ?? {})
    .filter(([path, p]) => path !== '' && !p.dev && !p.devOptional && !p.link)
    .map(([path, p]) => ({ path, name: p.name ?? nameOf(path), license: p.license, hasInstallScript: !!p.hasInstallScript }))
}

/**
 * Whether an SPDX expression is acceptable: "A OR B" is if either is, "A AND B" if both are, a plain name if it is allowed. Parentheses group.
 * An expression that cannot be read is not acceptable.
 */
export function licenseAllowed(expression, allowed) {
  if (typeof expression !== 'string' || expression.trim() === '') return false
  const tokens = expression.replace(/\(/g, ' ( ').replace(/\)/g, ' ) ').split(/\s+/).filter(Boolean)
  let at = 0
  const orExpr = () => {
    let ok = andExpr()
    while (tokens[at] === 'OR') {
      at += 1
      const next = andExpr()
      ok = ok || next
    }
    return ok
  }
  const andExpr = () => {
    let ok = atom()
    while (tokens[at] === 'AND') {
      at += 1
      const next = atom()
      ok = ok && next
    }
    return ok
  }
  const atom = () => {
    const token = tokens[at]
    at += 1
    if (token === '(') {
      const inner = orExpr()
      if (tokens[at] !== ')') throw new Error('unbalanced')
      at += 1
      return inner
    }
    if (token === undefined || token === ')' || token === 'OR' || token === 'AND') throw new Error('unreadable')
    return allowed.has(token.replace(/\+$/, ''))
  }
  try {
    const result = orExpr()
    return at === tokens.length && result
  } catch {
    return false
  }
}

/**
 * The problems found (an empty list when all is well).
 * `files` says what exists, for the checks of the safeguards: { npmrc: string|null, viteConfig: string|null, exists: (path) => boolean }.
 */
export function problemsWith(lock, review, files) {
  const problems = []
  const allowed = new Set(review.allowedLicenses ?? [])
  const replaced = review.replacedAtBuild ?? {}
  const exceptions = review.licenseExceptions ?? {}
  const scripts = review.installScripts ?? {}

  // The safeguards come first: they are why a replaced package is acceptable.
  if (!files.npmrc || !/^\s*ignore-scripts\s*=\s*true\s*$/m.test(files.npmrc)) problems.push('web/.npmrc must say ignore-scripts=true (no dependency may run a script when it is installed)')
  for (const [name, stand] of Object.entries(replaced)) {
    if (!files.exists(stand)) problems.push(`${name} is meant to be replaced by ${stand}, which does not exist`)
    if (!files.viteConfig || !files.viteConfig.includes(`'${name}'`)) problems.push(`${name} is meant to be replaced at build time, but web/vite.config.ts does not alias it`)
  }

  for (const p of productionPackages(lock)) {
    if (replaced[p.name]) continue
    if (!licenseAllowed(p.license, allowed) && !exceptions[p.name]) {
      problems.push(`${p.name}: licence ${p.license ?? '(none given)'} is not one this project can carry (review it and add it to tools/dependency-review.json with the reason, or replace it)`)
    }
    if (p.hasInstallScript && !scripts[p.name]) {
      problems.push(`${p.name}: runs a script when it is installed (review what it does and add it to tools/dependency-review.json, or avoid the package)`)
    }
  }
  return problems
}

if (process.argv[1]?.endsWith('check-dependencies.mjs')) {
  const read = (path) => (existsSync(root + path) ? readFileSync(root + path, 'utf8') : null)
  const lock = JSON.parse(read('web/package-lock.json'))
  const review = JSON.parse(read('tools/dependency-review.json'))
  const problems = problemsWith(lock, review, { npmrc: read('web/.npmrc'), viteConfig: read('web/vite.config.ts'), exists: (path) => existsSync(root + path) })
  if (problems.length > 0) {
    console.error('The dependencies of the web app have a problem:\n- ' + problems.join('\n- '))
    process.exit(1)
  }
  console.log(`${productionPackages(lock).length} production dependencies: licences and install scripts are as reviewed`)
}
