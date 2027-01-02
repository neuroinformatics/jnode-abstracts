# J-Node Abstract System

A web application to publish conference information and to collect, review and publish conference abstracts. It is
run by the INCF Japan Node and succeeds [GCA-Web](https://github.com/G-Node/GCA-Web), the conference application of the
German Neuroinformatics Node (G-Node), which is no longer maintained. It is a rewrite in Spring Boot and React that
follows the design of GCA-Web and took over its data.

- Public pages show the conferences with their schedules, locations, floor plans and accepted abstracts.
- Authors write abstracts with authors, affiliations, figures and references, and submit them for review.
- Conference owners review the submitted abstracts, assign them to presentation groups and numbers, and manage the
  conference settings.
- Site admins create conferences and accounts. There is no public sign up.

## Technology

- Backend: Spring Boot 4 (Java 17 or later), Spring Security, Spring Data JPA, MariaDB/MySQL (H2 for tests)
- Frontend: React 19, TypeScript, Redux Toolkit, React Bootstrap, built with Vite
- The frontend is built into the backend, so the application is a single executable jar.

## Requirements

- JDK 17 or later
- Node.js 26 and npm for frontend development. The Maven build downloads its own Node.js, so building the jar needs
  only the JDK.
- MariaDB or MySQL for production and for development with real data. The tests run on MariaDB 12.3 for every
  change, and were run on MariaDB 10.11 and MySQL 8.4 for version 1.1.0.

## Development

### Local configuration

Settings in `application.properties` in the working directory override the defaults in
`src/main/resources/application.properties`, which also lists the available settings as comments. The file in the
working directory is ignored by git, so keep local and production settings there. A minimal local configuration:

```properties
spring.datasource.url=jdbc:mariadb://localhost/abstracts
spring.datasource.username=abstracts
spring.datasource.password=secret
spring.jpa.hibernate.ddl-auto=validate

app.url=http://localhost:5173
app.admins=admin@example.com
app.path.banners=./banners
app.path.figures=./figures
app.mail.mock=true
```

Without a database setting the application uses an in-memory H2 database, which starts empty. As accounts are created
only by site admins, use a database with at least one account whose mail is listed in `app.admins`.

### Running

Start the backend on port 8080, skipping the frontend build:

```sh
./mvnw spring-boot:run -Dskip.npm -Dskip.installnodenpm
```

Start the frontend development server on port 5173, which forwards `/api` to the backend:

```sh
npm install
npm run dev
```

Then open <http://localhost:5173>. With `app.mail.mock=true`, mails such as password reset links are written to the
backend log instead of being sent.

### Tests, linting and formatting

| Command | Purpose |
| --- | --- |
| `./mvnw test` | Run the backend tests against an in-memory database. They ignore `application.properties` in the working directory. |
| `./mvnw test -Pmariadb` | Run the same tests on MariaDB 12.3 in a container, see below. |
| `./mvnw spotless:apply` | Format the Java sources (profile in `eclipse-formatter.xml`). |
| `./mvnw spotless:check` | Check the format of the Java sources. |
| `npm run test:e2e` | Test the packaged application in a browser, see below. |
| `npm run lint` | Lint and check the format of the frontend with Biome. |
| `npm run format` | Fix the lint findings and format the frontend with Biome. |

GitHub Actions runs the tests, the linting and the format checks for pull requests and for pushes to `main`. It runs the
tests on H2 and on MariaDB 12.3.

The browser tests in `e2e` need Google Chrome and the application packaged with `./mvnw clean package`. They start it on
port 8099 with an empty in-memory database and the accounts in `e2e/db`, and ignore `application.properties` in the
working directory. The report is written to `target/e2e/report`. With `E2E_IMAGE=<image>` they test a container image with
Docker instead, and write to `target/e2e-image`.

The profile `mariadb` needs Docker or Podman. Choose another version with `-Dtest.mariadb.version=10.11`, and add
`-Dskip.npm -Dskip.installnodenpm` to skip the frontend build. For Podman without root:

```sh
systemctl --user start podman.socket
export DOCKER_HOST=unix://$XDG_RUNTIME_DIR/podman/podman.sock
export TESTCONTAINERS_RYUK_DISABLED=true
```

### Changing the database schema

When an entity changes, add a script such as `src/main/resources/db/migration/V3__add_column.sql` with the matching
`ALTER TABLE` statements. Never edit a script that was released, as Flyway refuses to start when an applied script
changed. The scripts have to work for MariaDB, MySQL and H2, as the tests run them on H2 and MariaDB.

### Updating dependencies

Dependabot opens pull requests with updates of the direct dependencies once a month, see `.github/dependabot.yml`. GitHub
Actions tests them like any other pull request, and merges minor and patch updates on its own when all tests pass. Merge
major updates and updates of GitHub Actions by hand. If an update of the Maven wrapper fails at the line endings, run
`git add --renormalize .` on its branch and commit. These commands update the rest, or everything at once:

```sh
npx npm-check-updates -u  # raise the versions in package.json, with the targets in .ncurc.js
npm update                # also update the indirect dependencies locked in package-lock.json
npm audit
./mvnw versions:display-parent-updates versions:display-plugin-updates
```

`npm install` keeps the indirect dependencies at their locked versions, so run `npm update` before working around
findings of `npm audit` with `overrides`. The Spring Boot parent manages the versions of the Java dependencies, and
`nodeVersion` in `pom.xml` sets the Node.js used by the build, which Dependabot does not update. Packages kept on a major
version are listed both in `.ncurc.js` and in `.github/dependabot.yml`.

## Building

```sh
./mvnw clean package
```

This builds the frontend into `src/main/resources/static` and packages everything into
`target/abstracts-<version>.jar`. Run it with an `application.properties` in the working directory:

```sh
java -jar abstracts-<version>.jar
```

To build a container image from the packaged application, run `docker build -t abstracts .`.

## Configuration

Application settings:

| Setting | Default | Description |
| --- | --- | --- |
| `app.url` | `http://localhost:8080` | Base URL of the site, used for links in mails. |
| `app.admins` | (none) | Comma separated mail addresses of the site admins. |
| `app.read-only` | `false` | Only site admins can log in, everyone else just reads the published information. |
| `app.signing-key` | (random) | Secret key that signs the links in mails, at least 32 characters. With the default, links that were already sent stop working when the application restarts. |
| `app.path.banners` | `./banners` | Directory of the conference logos and thumbnails. |
| `app.path.figures` | `./figures` | Directory of the abstract figures. |
| `app.mail.mock` | `false` | Write mails to the log instead of sending them, for development only. |
| `app.mail.from.address` | `abstracts@example.com` | Sender address of mails. |
| `app.mail.from.name` | `The J-Node Abstract System` | Sender name of mails. |

Spring settings that matter in production:

| Setting | Description |
| --- | --- |
| `spring.datasource.url`, `.username`, `.password` | Database connection. |
| `spring.jpa.hibernate.ddl-auto=validate` | Checks on startup that the database schema fits the entities, see [Database](deploy/README.md#database). |
| `spring.mail.host`, `.port`, `.username`, `.password` and `spring.mail.properties.*` | SMTP server. The host defaults to `localhost`. |
| `server.servlet.session.cookie.secure=true` | Sends the session cookie over HTTPS only. |
| `server.request.header.forwarded.strategy=web-server` | Takes the client address from the `X-Forwarded-For` header of a reverse proxy, see [Settings](deploy/README.md#settings). |

## Deployment

[deploy/README.md](deploy/README.md) describes how to deploy the application with Docker or directly on a host, what to
check before starting a new version, and how to run it behind Apache httpd.

## Times

Times are stored without time zone. Conference dates and schedules are local times of the venue and are shown as
they are. Timestamps such as modification times are recorded in UTC, as the application runs in UTC, and are shown
in the time zone of the browser.

## Project structure

```text
src/main/java/jp/neuroinf/abstracts
  controller/   REST endpoints under /api, and forwarding of application paths to the frontend
  service/      business logic and permission checks
  entity/       JPA entities
  dto/, form/   response and request bodies
  core/         security and application configuration
  component/    mail, file storage, tokens and login attempt limiting
frontend/src
  features/     pages and Redux slices by feature (abstract, account, conference, user)
  api/          API clients
  entities/     types of the API data
e2e/            browser tests of the packaged application
deploy/         deployment guide and templates
scripts/        build helpers, e.g. copying MathJax so that the site serves it itself
```

## Acknowledgements

This system is based on the design of [GCA-Web](https://github.com/G-Node/GCA-Web) by the German Neuroinformatics Node
(G-Node), including its data model and review workflow. We thank the G-Node for developing GCA-Web and making it
available under an open source license.

## License

This project is licensed under the MIT License, see [LICENSE](LICENSE).
