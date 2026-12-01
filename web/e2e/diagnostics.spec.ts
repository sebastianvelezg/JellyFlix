import { expect, test } from '@playwright/test'
import type { MockServer } from '../test/mock/mockJellyfin'
import { signIn, startMock } from './helpers'

/** The diagnostic report of Settings > About: it says what is useful and leaves out what is private. */
let mock: MockServer
test.afterEach(async () => {
  await mock?.close()
})

test('the report names the app, the browser and the settings, and has no server address, account name or token', async ({ page, context }) => {
  await context.grantPermissions(['clipboard-read', 'clipboard-write'])
  mock = await startMock({ movieCount: 3 })
  await signIn(page, mock)
  // An error on the page is kept for the report (cleaned: no query, no token).
  await page.evaluate(() => {
    window.dispatchEvent(new ErrorEvent('error', { error: new Error('Failed to load http://example.invalid/x?api_key=SECRET123') }))
  })
  await page.evaluate(() => (location.hash = '#/settings'))
  await page.getByRole('tab', { name: 'About' }).click()
  await page.getByRole('button', { name: 'Copy diagnostic info' }).click()
  const report = page.getByRole('textbox', { name: 'Diagnostic info' })
  await expect(report).toBeVisible()
  const text = await report.inputValue()
  expect(text).toContain('Jellyflix Web')
  expect(text).toContain('Browser: ')
  expect(text).toContain('  eqPreset: flat')
  expect(text).toContain('Failed to load http://<server>/x')
  expect(text).not.toContain('SECRET123')
  expect(text).not.toContain(mock.url)
  expect(text).not.toContain('tester')
  // What went to the clipboard is the same report (a clipboard may change the line ends).
  const copied = await page.evaluate(() => navigator.clipboard.readText())
  expect(copied.replace(/\s+/g, ' ')).toBe(text.replace(/\s+/g, ' '))
})
