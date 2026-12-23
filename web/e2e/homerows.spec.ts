import { expect, test, type Page } from '@playwright/test'
import type { MockServer } from '../test/mock/mockJellyfin'
import { signIn, startMock } from './helpers'

/** Pinned collections and the merged "Continue watching" + "Next up" row of the home page, in real Chrome against the mock server. */
let mock: MockServer
test.afterEach(async () => {
  await mock?.close()
})

async function setUp(page: Page) {
  mock = await startMock({ movieCount: 6, seriesCount: 2, collections: 3 })
  mock.resume.set('m0004', 12 * 10_000_000)
  mock.user.lastPlayed.push('m0004')
  // A series whose first episode is watched: its second is "up next".
  mock.user.played.add('s0001-ep-1-1')
  mock.user.lastPlayed.push('s0001-ep-1-1')
  await signIn(page, mock, { start: '/', keep: true })
}

const continueRow = (page: Page) => page.getByRole('region', { name: 'Continue watching' })
const nextRow = (page: Page) => page.getByRole('region', { name: 'Next up' })

test('a collection can be pinned to the home page as a row of its own, and unpinned from Settings', async ({ page }) => {
  await setUp(page)
  await page.goto('/#/collections')
  await page.getByRole('button', { name: /Open collection Test Collection 002/ }).click()
  await page.getByRole('button', { name: 'Pin to home' }).click()
  await expect(page.getByRole('button', { name: 'Pinned to home' })).toHaveAttribute('aria-pressed', 'true')

  await page.goto('/#/')
  const row = page.getByRole('region', { name: 'Test Collection 002' })
  // Rows far down the page are only read when they come near the screen, and the page grows as the rows above arrive: down again until it is there.
  const scrolledTo = () =>
    expect(async () => {
      await page.evaluate(() => window.scrollTo(0, document.documentElement.scrollHeight))
      await expect(row.getByRole('button', { name: /Open Test Movie 004/ })).toBeVisible({ timeout: 700 })
    }).toPass()
  await scrolledTo()
  // It is kept for the next visit.
  await page.reload()
  await scrolledTo()

  await page.goto('/#/settings')
  await page.getByRole('tab', { name: 'Appearance' }).click()
  await page.getByRole('button', { name: 'Unpin all 1 collections' }).click()
  await page.goto('/#/')
  await expect(continueRow(page)).toBeVisible()
  await expect(page.getByRole('region', { name: 'Test Collection 002' })).toHaveCount(0)
})

test('with the rows merged, the next episodes sit in the Continue watching row and Next up has none', async ({ page }) => {
  await setUp(page)
  await expect(continueRow(page).getByRole('button', { name: /^Resume Test Movie 004/ })).toBeVisible()
  await expect(nextRow(page)).toBeVisible()

  await page.goto('/#/settings')
  await page.getByRole('tab', { name: 'Appearance' }).click()
  await page.getByRole('switch', { name: 'Continue watching and Next up in one row' }).check()
  await page.goto('/#/')
  await expect(continueRow(page).getByRole('button', { name: /^Resume Test Movie 004/ })).toBeVisible()
  await expect(continueRow(page).getByRole('button', { name: /Test Show 001/ })).toBeVisible()
  await expect(nextRow(page)).toHaveCount(0)
})
