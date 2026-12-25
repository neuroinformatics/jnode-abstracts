import { defineConfig, devices } from '@playwright/test';

const PORT = 8099;
const OUTPUT = 'target/e2e';
export const SERVER_LOG = `${OUTPUT}/server.log`;

// the packaged application on an empty database in memory; without the application.properties in the working directory,
// so that the tests never reach a real database
const SERVER_OPTIONS = [
  '--spring.config.location=classpath:/',
  `--server.port=${PORT}`,
  '--spring.datasource.url=jdbc:h2:mem:e2e;MODE=MariaDB;DB_CLOSE_DELAY=-1',
  '--spring.datasource.username=sa',
  '--spring.datasource.password=',
  '--spring.flyway.locations=classpath:db/migration,filesystem:e2e/db',
  '--app.admins=admin@example.com',
  `--app.url=http://localhost:${PORT}`,
  '--app.mail.mock=true',
  `--app.path.banners=${OUTPUT}/banners`,
  `--app.path.figures=${OUTPUT}/figures`,
];

export default defineConfig({
  testDir: 'e2e',
  outputDir: `${OUTPUT}/results`,
  reporter: [['list'], ['html', { outputFolder: `${OUTPUT}/report`, open: 'never' }]],
  forbidOnly: process.env.CI != null,
  // the runners of GitHub Actions are slower than a workstation
  timeout: 60_000,
  expect: { timeout: 10_000 },
  use: {
    baseURL: `http://localhost:${PORT}`,
    trace: 'retain-on-failure',
  },
  // the installed Google Chrome, so that no browser has to be downloaded
  projects: [{ name: 'chrome', use: { ...devices['Desktop Chrome'], channel: 'chrome' } }],
  webServer: {
    // the tests read the mails from the log
    command: `mkdir -p ${OUTPUT} && java -jar target/abstracts-*.jar ${SERVER_OPTIONS.map((option) => `'${option}'`).join(' ')} > ${SERVER_LOG} 2>&1`,
    url: `http://localhost:${PORT}/api/config`,
    reuseExistingServer: false,
  },
});
