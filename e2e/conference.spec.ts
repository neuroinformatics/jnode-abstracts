import { expect } from '@playwright/test';
import { ADMIN, createConference, saveSettings, signInAs, test } from './support.ts';

const CONFLICT = 'Someone else changed the settings of this conference';

test('creates a conference and opens it for submission', async ({ page }) => {
  await signInAs(page, ADMIN);
  await createConference(page, 'OPEN2030');
  await page.goto('/conference/OPEN2030');
  await expect(page.getByText('Submission is closed.')).toBeVisible();

  await page.getByRole('link', { name: 'Conference Settings' }).click();
  await saveSettings(page, { Submission: true });
  await page.goto('/conference/OPEN2030');
  await expect(page.getByText('Submission is open!')).toBeVisible();
});

test('keeps the input in the other tabs when saving one', async ({ page }) => {
  await signInAs(page, ADMIN);
  await createConference(page, 'TABS2030');
  const info = page.getByPlaceholder('Conference info data. Use markdown.');
  await page.getByRole('button', { name: 'Info text' }).click();
  await info.fill('Bring a **poster**.');

  await page.getByRole('button', { name: 'General' }).click();
  await saveSettings(page, { Submission: true });
  await page.getByRole('button', { name: 'Info text' }).click();
  await expect(info).toHaveValue('Bring a **poster**.');

  await page.getByRole('link', { name: 'Conference abstracts and submission' }).click();
  const dialog = page.getByRole('dialog');
  await expect(dialog).toContainText('There are unsaved changes in: Info text.');
  await dialog.getByRole('button', { name: 'Stay' }).click();

  await page.getByRole('button', { name: 'Save', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Save', exact: true })).toBeDisabled();
  await page.goto('/conference/TABS2030');
  await expect(page.locator('strong', { hasText: 'poster' })).toBeVisible();
});

test('does not overwrite settings that someone else changed', async ({ page, context }) => {
  await signInAs(page, ADMIN);
  await createConference(page, 'CONFLICT2030');
  const other = await context.newPage();
  await other.goto(page.url());
  await expect(other.getByLabel('Name', { exact: true })).toHaveValue('Conference CONFLICT2030');

  await page.getByLabel('Name', { exact: true }).fill('First');
  await saveSettings(page, {});
  await other.getByLabel('Name', { exact: true }).fill('Second');
  await other.getByRole('button', { name: 'Save', exact: true }).click();
  await expect(other.getByText(CONFLICT)).toBeVisible();
  await expect(other.getByLabel('Name', { exact: true })).toHaveValue('Second');

  await other.getByRole('button', { name: 'Discard my changes and load the current settings' }).click();
  await expect(other.getByText(CONFLICT)).toBeHidden();
  await expect(other.getByLabel('Name', { exact: true })).toHaveValue('First');
});
