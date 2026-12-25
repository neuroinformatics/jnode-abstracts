import { readFile } from 'node:fs/promises';
import { test as base, expect, type Page } from '@playwright/test';
import { SERVER_LOG } from '../playwright.config.ts';

export const ADMIN = { mail: 'admin@example.com', name: 'Ada Admin' };
export const AUTHOR = { mail: 'author@example.com', name: 'Alan Author' };
export const COAUTHOR = { mail: 'coauthor@example.com', name: 'Cora Coauthor' };
export const PASSWORD = 'browser-tests';

/**
 * Fails a test when a page throws an error or does something that the content security policy forbids.
 */
export const test = base.extend<{ pageErrors: string[] }>({
  pageErrors: [
    async ({ context }, use) => {
      const errors: string[] = [];
      // map tiles and other data from outside are neither needed nor reliable here
      await context.route(
        (url) => url.hostname !== 'localhost',
        (route) => route.abort(),
      );
      context.on('weberror', (error) => errors.push(error.error().message));
      context.on('console', (message) => {
        if (message.type() === 'error' && message.text().includes('Content Security Policy')) {
          errors.push(message.text());
        }
      });
      await use(errors);
      expect(errors).toEqual([]);
    },
    { auto: true },
  ],
});

export const signIn = async (page: Page, mail: string, password: string): Promise<void> => {
  await page.goto('/login');
  await page.getByPlaceholder('Email').fill(mail);
  await page.getByPlaceholder('Password').fill(password);
  await page.getByRole('button', { name: 'Sign in' }).click();
};

export const signInAs = async (page: Page, account: { mail: string; name: string }): Promise<void> => {
  await signIn(page, account.mail, PASSWORD);
  await expect(page.getByRole('button', { name: account.name })).toBeVisible();
};

export const signOut = async (page: Page): Promise<void> => {
  await page.locator('#basic-nav-dropdown').click();
  await page.getByRole('link', { name: 'Logout' }).click();
  await expect(page.getByRole('link', { name: 'Login' })).toBeVisible();
};

/**
 * Creates a conference as the signed in admin, which ends on its settings page.
 */
export const createConference = async (page: Page, shortName: string): Promise<void> => {
  await page.goto('/dashboard/conference');
  await page.getByLabel('Name', { exact: true }).fill(`Conference ${shortName}`);
  await page.getByLabel('Short name').fill(shortName);
  await page.getByLabel('Start date').fill('2030-10-01');
  await page.getByLabel('End date').fill('2030-10-03');
  await page.getByLabel('Submission deadline').fill('2030-06-30');
  await page.getByRole('button', { name: 'Create' }).click();
  await expect(page.getByText('Conference successfully created.')).toBeVisible();
  await expect(page).toHaveURL(/\/dashboard\/conference\/[^/]+$/);
};

/**
 * Changes check boxes on the settings page of a conference, and saves them.
 */
export const saveSettings = async (page: Page, settings: Record<string, boolean>): Promise<void> => {
  for (const [name, checked] of Object.entries(settings)) {
    await page.getByRole('checkbox', { name }).setChecked(checked);
  }
  await page.getByRole('button', { name: 'Save', exact: true }).click();
  await expect(page.getByText('Settings successfully updated.')).toBeVisible();
};

/**
 * Saves a new abstract with a title, which ends on its editor page.
 */
export const createAbstract = async (page: Page, shortName: string, title: string): Promise<void> => {
  await page.goto(`/conference/${shortName}/submission`);
  await page.getByLabel('Title', { exact: true }).fill(title);
  await page.getByRole('button', { name: 'Save' }).first().click();
  await expect(page.getByText('Abstract successfully saved.')).toBeVisible();
  await expect(page).toHaveURL(/\/myabstracts\/[^/]+\/edit$/);
};

/**
 * Waits for a mail in the log of the server, and gives what the first group of the pattern matches in the latest one.
 */
export const findInMail = async (to: string, pattern: RegExp): Promise<string> => {
  let found: string | undefined;
  await expect(async () => {
    const mails = (await readFile(SERVER_LOG, 'utf8')).split('Mail not sent, as app.mail.mock is set:');
    found = mails
      .filter((mail) => mail.includes(`To: ${to}`))
      .map((mail) => mail.match(pattern)?.[1])
      .findLast((match) => match != null);
    expect(found).toBeDefined();
  }).toPass();
  return found ?? '';
};
