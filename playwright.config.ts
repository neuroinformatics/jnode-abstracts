import { defineConfig, devices } from '@playwright/test';

// the image to test instead of target/abstracts-<version>.jar
const IMAGE = process.env.E2E_IMAGE;
const PORT = IMAGE ? 8098 : 8099;
const OUTPUT = IMAGE ? 'target/e2e-image' : 'target/e2e';
// writable for the application
const DATA = IMAGE ? '/tmp' : OUTPUT;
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
  `--app.path.banners=${DATA}/banners`,
  `--app.path.figures=${DATA}/figures`,
];

// with a read-only file system and without privileges, as the image should run in production
const START = IMAGE
  ? `docker run --rm --network host --read-only --tmpfs /tmp --cap-drop ALL --security-opt no-new-privileges --security-opt label=disable --volume ./e2e/db:/var/lib/abstracts/e2e/db:ro ${IMAGE}`
  : 'java -jar target/abstracts-*.jar';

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
    command: `mkdir -p ${OUTPUT} && ${START} ${SERVER_OPTIONS.map((option) => `'${option}'`).join(' ')} > ${SERVER_LOG} 2>&1`,
    url: `http://localhost:${PORT}/api/config`,
    reuseExistingServer: false,
    // docker run passes the signal on to the container, which would go on running otherwise
    gracefulShutdown: { signal: 'SIGTERM', timeout: 10_000 },
  },
});
