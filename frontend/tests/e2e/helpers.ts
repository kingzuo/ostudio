import { expect, type Page } from '@playwright/test';

export async function signIn(page: Page) {
  const username = process.env.OSTUDIO_TEST_USERNAME;
  const password = process.env.OSTUDIO_TEST_PASSWORD;
  if (!username || !password) {
    throw new Error('Set OSTUDIO_TEST_USERNAME and OSTUDIO_TEST_PASSWORD before running authenticated E2E tests.');
  }

  await page.goto('/');
  const dialog = page.locator('.el-dialog').filter({ hasText: '登录 OStudio' });
  await expect(dialog).toBeVisible();
  await dialog.locator('input').nth(0).fill(username);
  await dialog.locator('input').nth(1).fill(password);
  await dialog.getByRole('button', { name: '登录' }).click();
  await expect(dialog).toBeHidden({ timeout: 15_000 });
  await expect(page.locator('.top-actions')).toContainText(username);
  await expect(page.locator('.sidebar')).toBeVisible();
}

export function uniqueName(prefix: string) {
  return `${prefix}-e2e-${Date.now()}-${Math.random().toString(16).slice(2, 8)}`;
}
