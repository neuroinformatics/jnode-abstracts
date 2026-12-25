import { expect } from '@playwright/test';
import { ADMIN, findInMail, signIn, signInAs, signOut, test } from './support.ts';

test('creates an account, whose user changes the password and the address', async ({ page }) => {
  const user = { mail: 'nina@example.com', name: 'Nina New' };
  await signInAs(page, ADMIN);
  await page.goto('/dashboard/accounts');
  await page.getByLabel('Email').fill(user.mail);
  await page.getByLabel('First name').fill('Nina');
  await page.getByLabel('Last name').fill('New');
  await page.getByRole('button', { name: 'Create' }).click();
  await expect(page.getByText('Account successfully created.')).toBeVisible();
  await expect(page.getByRole('row', { name: /nina@example\.com/ })).toBeVisible();
  await signOut(page);

  // the generated password from the mail
  const generated = await findInMail(user.mail, /Password: (\S+)/);
  await signIn(page, user.mail, generated);
  await expect(page.getByRole('button', { name: user.name })).toBeVisible();
  await page.goto('/password');
  await page.getByPlaceholder('Enter Current Password').fill(generated);
  await page.getByPlaceholder('Enter New Password').fill('changed-password-1');
  await page.getByPlaceholder('Confirm New Password').fill('changed-password-1');
  await page.getByRole('button', { name: 'Save Changes' }).click();
  await expect(page.getByText('Password successfully changed.')).toBeVisible();

  // a new address counts once it is confirmed
  await page.goto('/email');
  await page.getByPlaceholder('Enter New E-Mail Address').fill('new.nina@example.com');
  await page.getByPlaceholder('Confirm New E-Mail Address').fill('new.nina@example.com');
  await page.getByPlaceholder('Enter Your Current Password').fill('changed-password-1');
  await page.getByRole('button', { name: 'Send Confirmation Mail' }).click();
  await expect(page.getByText('A URL to confirm the change has been sent')).toBeVisible();
  await page.goto(await findInMail('new.nina@example.com', /(http\S+confirmemail\S+)/));
  await page.getByRole('button', { name: 'Confirm E-Mail Address' }).click();
  await expect(page.getByText('E-Mail address successfully changed.')).toBeVisible();
  await page.goto('/myabstracts');
  if (new URL(page.url()).pathname !== '/login') {
    await signOut(page);
  }
  await signIn(page, 'new.nina@example.com', 'changed-password-1');
  await expect(page.getByRole('button', { name: user.name })).toBeVisible();
});

test('resets a forgotten password, and deactivates an account', async ({ page }) => {
  const mail = 'fred@example.com';
  await signInAs(page, ADMIN);
  await page.goto('/dashboard/accounts');
  await page.getByLabel('Email').fill(mail);
  await page.getByLabel('First name').fill('Fred');
  await page.getByLabel('Last name').fill('Forgetful');
  await page.getByRole('button', { name: 'Create' }).click();
  await expect(page.getByText('Account successfully created.')).toBeVisible();
  await signOut(page);

  await page.goto('/login');
  await page.getByRole('link', { name: 'Forgot password?' }).click();
  await page.getByPlaceholder('your@email.com').fill(mail);
  await page.getByRole('button', { name: 'Request to reset password' }).click();
  await expect(page.getByText('If an account exists for this address')).toBeVisible();
  await page.goto(await findInMail(mail, /(http\S+resetpassword\S+)/));
  await page.getByPlaceholder('Enter New Password').fill('reset-password-1');
  await page.getByPlaceholder('Confirm New Password').fill('reset-password-1');
  await page.getByRole('button', { name: 'Set new password' }).click();
  await expect(page.getByText('Password was changed.')).toBeVisible();
  await signIn(page, mail, 'reset-password-1');
  await expect(page.getByRole('button', { name: 'Fred Forgetful' })).toBeVisible();
  await signOut(page);

  await signInAs(page, ADMIN);
  await page.goto('/dashboard/accounts');
  const row = page.getByRole('row', { name: /fred@example\.com/ });
  await row.getByRole('button', { name: 'Edit' }).click();
  await page.getByRole('dialog').getByLabel('Active (inactive accounts cannot log in)').uncheck();
  await page.getByRole('dialog').getByRole('button', { name: 'Save' }).click();
  await expect(row.getByText('Inactive')).toBeVisible();
  await signOut(page);
  await signIn(page, mail, 'reset-password-1');
  await expect(page.getByText('Invalid credential')).toBeVisible();
});
