import assert from 'node:assert/strict'
import { test } from 'node:test'
import { problemsWith, versionsOf } from './check-version.mjs'

const files = (over = {}) => ({
  webPackage: JSON.stringify({ version: '2.1.0' }),
  webLock: JSON.stringify({ version: '2.1.0', packages: { '': { version: '2.1.0' } } }),
  gradle: 'versionCode = 40\n        versionName = "2.1.0"\n',
  changelog: '# Changelog\n\n## [Unreleased]\n\n## [2.1.0] - 2026-12-01\n\n## [2.0.0] - 2026-11-25\n',
  ...over,
})

test('everything the same is fine', () => {
  assert.deepEqual(problemsWith(versionsOf(files())), [])
})

test('the newest released entry of the changelog is the one that counts, not Unreleased', () => {
  assert.equal(versionsOf(files())['CHANGELOG.md'], '2.1.0')
})

test('a place that says another version is named', () => {
  const problems = problemsWith(versionsOf(files({ gradle: 'versionName = "2.0.0"' })))
  assert.equal(problems.length, 1)
  assert.match(problems[0], /tv\/app\/build.gradle.kts says 2.0.0/)
})

test('the lockfile and the changelog are checked too', () => {
  assert.equal(problemsWith(versionsOf(files({ webLock: JSON.stringify({ version: '2.0.0', packages: { '': { version: '2.0.0' } } }) }))).length, 2)
  assert.equal(problemsWith(versionsOf(files({ changelog: '## [Unreleased]\n\n## [2.0.0] - x\n' }))).length, 1)
})

test('a place with no version at all is a problem', () => {
  assert.match(problemsWith(versionsOf(files({ gradle: 'nothing' })))[0], /no version found/)
})

test('a tag has to be the version', () => {
  assert.deepEqual(problemsWith(versionsOf(files()), 'v2.1.0'), [])
  assert.match(problemsWith(versionsOf(files()), 'v2.0.0')[0], /tag v2.0.0 is not version 2.1.0/)
})
