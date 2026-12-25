import { expect } from '@playwright/test';
import {
  ADMIN,
  AUTHOR,
  COAUTHOR,
  createAbstract,
  createConference,
  saveSettings,
  signInAs,
  signOut,
  test,
} from './support.ts';

// an image of one pixel
const PNG = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==',
  'base64',
);

test('takes an abstract from the submission to the publication', async ({ page }) => {
  await signInAs(page, ADMIN);
  await createConference(page, 'PAPER2030');
  await saveSettings(page, { Submission: true });
  const settingsUrl = page.url();
  await signOut(page);

  // the author writes and submits it
  await signInAs(page, AUTHOR);
  await createAbstract(page, 'PAPER2030', 'Spikes in the cortex');
  await expect(page.getByText('The text is empty.')).toBeVisible();
  // the form starts with one empty author and one empty affiliation
  await page.getByLabel('Institution of affiliation 1').fill('RIKEN');
  await page.getByLabel('First name of author 1').fill('Alan');
  await page.getByLabel('Last name of author 1').fill('Author');
  await page.getByRole('checkbox', { name: '1', exact: true }).check();
  await page.getByLabel('Abstract', { exact: true }).fill('Rates follow $r = n / t$.');
  await expect(page.getByText('To be fixed before submission:')).toBeHidden();
  await page.getByRole('button', { name: 'Submit', exact: true }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Submit' }).click();
  await expect(page.getByText('The abstract has been submitted.')).toBeVisible();
  await signOut(page);

  // the admin accepts and publishes it
  await signInAs(page, ADMIN);
  await page.goto(`${settingsUrl}/abstracts`);
  const row = page.getByRole('row', { name: /Spikes in the cortex/ });
  for (const state of ['In Review', 'Accepted']) {
    await row.getByRole('button', { name: 'State' }).click();
    await row.getByRole('button', { name: state }).click();
    await expect(row.locator('.badge')).toHaveText(state);
  }
  await page.goto(settingsUrl);
  await saveSettings(page, { Submission: false, Published: true });
  await signOut(page);

  // everyone can read it
  await page.goto('/conference/PAPER2030/abstracts');
  await page.getByRole('link', { name: /Spikes in the cortex/ }).click();
  await expect(page.getByText('RIKEN')).toBeVisible();
  await expect(page.locator('mjx-container')).toBeVisible();

  // users collect it
  await signInAs(page, AUTHOR);
  await page.goto('/myabstracts');
  await page
    .getByRole('row', { name: /Spikes in the cortex/ })
    .getByRole('link', { name: 'View' })
    .click();
  await page.getByRole('button', { name: 'Add to favourites' }).click();
  await expect(page.getByRole('button', { name: 'Remove from favourites' })).toBeVisible();
  await page.goto('/favouriteabstracts');
  await expect(page.getByRole('link', { name: /Spikes in the cortex/ })).toBeVisible();
});

test('warns of unsaved changes, and adds figures', async ({ page }) => {
  await signInAs(page, ADMIN);
  await createConference(page, 'FIGURE2030');
  await page.getByLabel('Max. Figs.').fill('1');
  await saveSettings(page, { Submission: true });
  await createAbstract(page, 'FIGURE2030', 'A figure');

  await page.getByLabel('Title', { exact: true }).fill('Changed');
  await page.getByRole('link', { name: 'Conference abstracts and submission' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Stay' }).click();
  await expect(page.getByLabel('Title', { exact: true })).toHaveValue('Changed');

  await page.getByLabel('Figure file').setInputFiles({ name: 'figure.png', mimeType: 'image/png', buffer: PNG });
  await page.getByLabel('Figure caption').fill('One pixel');
  await page.getByRole('button', { name: 'Upload' }).click();
  await expect(page.getByLabel('Caption of figure 1')).toHaveValue('One pixel');
  await expect(page.getByRole('img', { name: 'Figure 1' })).toHaveJSProperty('naturalWidth', 1);
  // uploading a figure leaves the unsaved title alone
  await expect(page.getByLabel('Title', { exact: true })).toHaveValue('Changed');
});

test('does not overwrite an abstract that someone else changed', async ({ page, context }) => {
  await signInAs(page, ADMIN);
  await createConference(page, 'EDIT2030');
  await saveSettings(page, { Submission: true });
  await createAbstract(page, 'EDIT2030', 'Original');
  const other = await context.newPage();
  await other.goto(page.url());
  await expect(other.getByLabel('Title', { exact: true })).toHaveValue('Original');

  await page.getByLabel('Title', { exact: true }).fill('First');
  await page.getByRole('button', { name: 'Save' }).first().click();
  await expect(page.getByRole('button', { name: 'Save' }).first()).toBeDisabled();
  await other.getByLabel('Title', { exact: true }).fill('Second');
  await other.getByRole('button', { name: 'Save' }).first().click();
  await expect(other.getByText('Someone else changed this abstract')).toBeVisible();
  await expect(other.getByLabel('Title', { exact: true })).toHaveValue('Second');

  await other.getByRole('button', { name: 'Discard my changes and load the current version' }).click();
  await expect(other.getByLabel('Title', { exact: true })).toHaveValue('First');
});

test('combines the changes of the co-editors', async ({ page, context }) => {
  await signInAs(page, ADMIN);
  await createConference(page, 'TEAM2030');
  await saveSettings(page, { Submission: true });
  await createAbstract(page, 'TEAM2030', 'Written together');
  const other = await context.newPage();
  await other.goto(page.url());
  await expect(other.getByLabel('Email of the co-editor')).toBeVisible();

  const add = async (editor: typeof page, mail: string) => {
    await editor.getByLabel('Email of the co-editor').fill(mail);
    await editor.getByRole('button', { name: 'Add', exact: true }).click();
    await expect(editor.getByRole('button', { name: `Remove ${mail}` })).toBeVisible();
  };
  await add(page, AUTHOR.mail);
  // this page does not show the first change yet
  await add(other, COAUTHOR.mail);
  await expect(other.getByRole('button', { name: `Remove ${AUTHOR.mail}` })).toBeVisible();
  await page.getByRole('button', { name: `Remove ${AUTHOR.mail}` }).click();
  await expect(page.getByRole('button', { name: `Remove ${AUTHOR.mail}` })).toBeHidden();
  await expect(page.getByRole('button', { name: `Remove ${COAUTHOR.mail}` })).toBeVisible();
});
