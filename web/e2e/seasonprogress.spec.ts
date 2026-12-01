import { expect, test, type Page } from '@playwright/test'
import type { MockServer } from '../test/mock/mockJellyfin'
import { signIn, startMock } from './helpers'

/** How much of each season is watched, on the series page, in real Chrome against the mock server. */
let mock: MockServer
test.afterEach(async () => {
  await mock?.close()
})

const tabs = (page: Page) => page.getByRole('navigation', { name: 'Sections' })

test('the series page says how many episodes of the season are watched', async ({ page }) => {
  mock = await startMock({ movieCount: 3, seriesCount: 2 })
  await signIn(page, mock)
  await tabs(page).getByRole('button', { name: 'Series' }).click()
  await page.getByRole('region', { name: 'All series' }).getByRole('button', { name: /Open Test Show 001/ }).click()
  await expect(page.getByRole('heading', { name: 'Test Show 001', level: 1 })).toBeVisible()
  const progress = page.getByTestId('season-progress')
  await expect(progress).toContainText(/\d+ of \d+ watched/)
})
