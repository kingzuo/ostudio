import { test, expect } from '@playwright/test';

test('OStudio frontend loads without an uncaught browser error', async ({ page }) => {
  const pageErrors: string[] = [];
  page.on('pageerror', error => pageErrors.push(error.message));

  await page.goto('/');
  await expect(page.locator('body')).toBeVisible();
  await expect(page.locator('#app')).toBeVisible();

  expect(pageErrors, 'uncaught browser errors').toEqual([]);
});
