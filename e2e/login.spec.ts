import { expect } from '@playwright/test';
import { ADMIN, AUTHOR, signIn, signInAs, signOut, test } from './support.ts';

test('signs in and out', async ({ page }) => {
  await signInAs(page, AUTHOR);
  await page.reload();
  await expect(page.getByRole('button', { name: AUTHOR.name })).toBeVisible();
  await signOut(page);
  await page.goto('/myabstracts');
  await expect(page).toHaveURL('/login');
});

test('signs out when the logout page is opened directly', async ({ page }) => {
  await signInAs(page, AUTHOR);
  await page.goto('/logout');
  // the page moves on when this is done
  await expect(page).toHaveURL('/conferences');
  await expect(page.getByRole('link', { name: 'Login' })).toBeVisible();
  await page.goto('/myabstracts');
  await expect(page).toHaveURL('/login');
});

test('leaves the logout page without a login', async ({ page }) => {
  await page.goto('/logout');
  await expect(page).toHaveURL('/conferences');
});

test('refuses a wrong password', async ({ page }) => {
  await signIn(page, AUTHOR.mail, 'wrong');
  await expect(page.getByText('Invalid credential')).toBeVisible();
  await expect(page).toHaveURL('/login');
});

test('offers the administration to site admins only', async ({ page }) => {
  await signInAs(page, AUTHOR);
  await page.goto('/dashboard/conference');
  await expect(page.getByLabel('Short name')).toBeHidden();
  await signOut(page);
  await signInAs(page, ADMIN);
  await page.goto('/dashboard/conference');
  await expect(page.getByLabel('Short name')).toBeVisible();
});
