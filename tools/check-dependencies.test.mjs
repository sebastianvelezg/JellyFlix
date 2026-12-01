import assert from 'node:assert/strict'
import { test } from 'node:test'
import { licenseAllowed, nameOf, problemsWith, productionPackages } from './check-dependencies.mjs'

const allowed = new Set(['MIT', 'ISC', 'Apache-2.0', 'MPL-2.0'])
const review = (over = {}) => ({ allowedLicenses: [...allowed], licenseExceptions: {}, replacedAtBuild: {}, installScripts: {}, ...over })
const files = (over = {}) => ({ npmrc: 'ignore-scripts=true\n', viteConfig: "alias: { 'x': 'y' }", exists: () => true, ...over })
const lockOf = (packages) => ({ packages: { '': {}, ...packages } })

test('a plain licence is allowed or not', () => {
  assert.equal(licenseAllowed('MIT', allowed), true)
  assert.equal(licenseAllowed('GPL-3.0', allowed), false)
  assert.equal(licenseAllowed('AGPL-3.0-or-later', allowed), false)
  assert.equal(licenseAllowed(undefined, allowed), false)
  assert.equal(licenseAllowed('', allowed), false)
})

test('OR needs one allowed choice, AND needs all of them', () => {
  assert.equal(licenseAllowed('(MIT OR GPL-3.0)', allowed), true)
  assert.equal(licenseAllowed('GPL-3.0 OR LGPL-2.1', allowed), false)
  assert.equal(licenseAllowed('MIT AND ISC', allowed), true)
  assert.equal(licenseAllowed('MIT AND GPL-3.0', allowed), false)
  assert.equal(licenseAllowed('LGPL-2.1-or-later AND (FTL OR MIT) AND MIT', allowed), false)
  assert.equal(licenseAllowed('MIT AND (ISC OR GPL-2.0-only) AND Apache-2.0', allowed), true)
})

test('an expression that cannot be read is not allowed', () => {
  for (const bad of ['MIT AND', '(MIT', 'MIT)', 'OR MIT', 'MIT OR OR ISC']) assert.equal(licenseAllowed(bad, allowed), false, bad)
})

test('"or later" is the same licence', () => {
  assert.equal(licenseAllowed('MIT+', allowed), true)
})

test('the name of a package is read from the nested path', () => {
  assert.equal(nameOf('node_modules/react'), 'react')
  assert.equal(nameOf('node_modules/a/node_modules/@b/c'), '@b/c')
})

test('only production packages are looked at', () => {
  const lock = lockOf({
    'node_modules/ok': { license: 'MIT' },
    'node_modules/tool': { license: 'GPL-3.0', dev: true },
    'node_modules/maybe': { license: 'GPL-3.0', devOptional: true },
    'node_modules/linked': { link: true },
  })
  assert.deepEqual(productionPackages(lock).map((p) => p.name), ['ok'])
  assert.deepEqual(problemsWith(lock, review(), files()), [])
})

test('a copyleft production package fails the check', () => {
  const lock = lockOf({ 'node_modules/bad': { license: 'GPL-3.0' } })
  const problems = problemsWith(lock, review(), files())
  assert.equal(problems.length, 1)
  assert.match(problems[0], /bad: licence GPL-3.0/)
})

test('a package with no licence given fails the check', () => {
  assert.equal(problemsWith(lockOf({ 'node_modules/mystery': {} }), review(), files()).length, 1)
})

test('a reviewed exception passes, with its reason on file', () => {
  const lock = lockOf({ 'node_modules/lgpl': { license: 'LGPL-2.1-or-later' } })
  assert.equal(problemsWith(lock, review(), files()).length, 1)
  assert.deepEqual(problemsWith(lock, review({ licenseExceptions: { lgpl: 'shipped as separate files' } }), files()), [])
})

test('an install script fails the check until it is reviewed', () => {
  const lock = lockOf({ 'node_modules/noisy': { license: 'MIT', hasInstallScript: true } })
  assert.match(problemsWith(lock, review(), files())[0], /noisy: runs a script when it is installed/)
  assert.deepEqual(problemsWith(lock, review({ installScripts: { noisy: 'builds a native part, read it' } }), files()), [])
})

test('losing ignore-scripts fails the check', () => {
  assert.match(problemsWith(lockOf({}), review(), files({ npmrc: null }))[0], /ignore-scripts=true/)
  assert.match(problemsWith(lockOf({}), review(), files({ npmrc: '# ignore-scripts=true\n' }))[0], /ignore-scripts=true/)
  assert.match(problemsWith(lockOf({}), review(), files({ npmrc: 'ignore-scripts=false\n' }))[0], /ignore-scripts=true/)
})

test('a package replaced at build time passes only while its replacement and its alias are there', () => {
  const lock = lockOf({ 'node_modules/gpl': { license: 'GPL-3.0', hasInstallScript: true } })
  const r = review({ replacedAtBuild: { gpl: 'web/vendor/gpl.js' } })
  assert.deepEqual(problemsWith(lock, r, files({ viteConfig: "'gpl': 'x'" })), [])
  assert.match(problemsWith(lock, r, files({ viteConfig: "'gpl': 'x'", exists: () => false }))[0], /does not exist/)
  assert.match(problemsWith(lock, r, files({ viteConfig: 'nothing' }))[0], /does not alias it/)
})
