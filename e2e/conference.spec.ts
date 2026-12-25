import { expect } from '@playwright/test';
import { ADMIN, AUTHOR, createConference, saveSettings, signInAs, signOut, test } from './support.ts';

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

test('shows groups, the schedule, the map and floor plans', async ({ page }) => {
  await signInAs(page, ADMIN);
  await createConference(page, 'PLAN2030');
  const save = page.getByRole('button', { name: 'Save', exact: true });

  await page.getByRole('button', { name: 'Groups' }).click();
  const group = page.locator('input[form="group"]');
  await group.nth(0).fill('1');
  await group.nth(1).fill('P');
  await group.nth(2).fill('Poster');
  await page.getByRole('button', { name: 'Create' }).click();
  await save.click();
  await expect(save).toBeDisabled();

  await page.getByRole('button', { name: 'Schedule' }).click();
  const schedule = page.getByPlaceholder('Conference schedule information.');
  await schedule.fill('[{');
  await save.click();
  await expect(page.getByText('Data is not formatted according to well-formed JSON.')).toBeVisible();
  await schedule.fill(
    JSON.stringify([{ title: 'Opening remarks', date: '2030-10-01', start: '09:00', end: '10:00', type: 'talk' }]),
  );
  await save.click();
  await expect(save).toBeDisabled();

  await page.getByRole('button', { name: 'Maps' }).click();
  await page.getByPlaceholder('Conference geo information in GeoJSON format.').fill(
    JSON.stringify({
      type: 'FeatureCollection',
      features: [
        {
          type: 'Feature',
          geometry: { type: 'Point', coordinates: [139.61, 35.78] },
          properties: { name: 'Main hall', description: 'Second floor', floorplans: ['/floor.png'] },
        },
      ],
    }),
  );
  await save.click();
  await expect(save).toBeDisabled();

  await page.goto('/conference/PLAN2030/schedule');
  await expect(page.getByText('Opening remarks').first()).toBeVisible();
  await page.goto('/conference/PLAN2030/locations');
  await page.locator('.leaflet-marker-icon').click();
  await expect(page.getByText('Main hall')).toBeVisible();
  await page.goto('/conference/PLAN2030/floorplans');
  await expect(page.getByRole('heading', { name: 'Main hall' })).toBeVisible();
});

test('gives a conference to another owner, and deletes it', async ({ page }) => {
  await signInAs(page, ADMIN);
  await createConference(page, 'OWNER2030');
  const settingsUrl = page.url();
  await page.getByRole('button', { name: 'Owner' }).click();
  await page.getByPlaceholder('enter a valid e-mail here').fill(AUTHOR.mail);
  await page.getByRole('button', { name: 'Add', exact: true }).click();
  await expect(page.getByRole('listitem').filter({ hasText: AUTHOR.mail })).toBeVisible();
  await page.getByRole('button', { name: 'Save changes' }).click();
  await expect(page.getByText('Owners successfully updated.')).toBeVisible();
  await signOut(page);

  // owners change the settings, but only site admins delete the conference
  await signInAs(page, AUTHOR);
  await page.goto(settingsUrl);
  await saveSettings(page, { Submission: true });
  await expect(page.getByRole('button', { name: 'Delete' })).toBeHidden();
  await signOut(page);

  await signInAs(page, ADMIN);
  await page.goto(settingsUrl);
  await page.getByRole('button', { name: 'Delete' }).click();
  await expect(page.getByRole('button', { name: 'Delete conference' })).toBeDisabled();
  await page.getByLabel('Type OWNER2030 to confirm:').fill('OWNER2030');
  await page.getByRole('button', { name: 'Delete conference' }).click();
  await expect(page.getByText('Conference successfully deleted.')).toBeVisible();
  await page.goto('/conferences');
  await expect(page.getByText('Conference abstracts and submission')).toBeVisible();
  await expect(page.getByText('Conference OWNER2030')).toBeHidden();
});
