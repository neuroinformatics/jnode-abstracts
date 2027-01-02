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
- MariaDB or MySQL for production and for development with real data. The tests run on MariaDB 10.11 and 12.3 for
  every change, and were run on MySQL 8.4 for version 1.1.0.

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
| `./mvnw test -Pmariadb` | Run the same tests on MariaDB 10.11 in a container, see below. |
| `./mvnw spotless:apply` | Format the Java sources (profile in `eclipse-formatter.xml`). |
| `./mvnw spotless:check` | Check the format of the Java sources. |
| `npm run test:e2e` | Test the packaged application in a browser, see below. |
| `npm run lint` | Lint and check the format of the frontend with Biome. |
| `npm run format` | Fix the lint findings and format the frontend with Biome. |

GitHub Actions runs the tests, the linting and the format checks for pull requests and for pushes to `main`. It runs the
tests on H2 and on each supported version of MariaDB.

The browser tests in `e2e` need Google Chrome and the application packaged with `./mvnw clean package`. They start it on
port 8099 with an empty in-memory database and the accounts in `e2e/db`, and ignore `application.properties` in the
working directory. The report is written to `target/e2e/report`. With `E2E_IMAGE=<image>` they test a container image with
Docker instead, and write to `target/e2e-image`.

The profile `mariadb` needs Docker or Podman. Choose another version with `-Dtest.mariadb.version=12.3`, and add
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
| `spring.jpa.hibernate.ddl-auto=validate` | Checks on startup that the database schema fits the entities, see below. |
| `spring.mail.host`, `.port`, `.username`, `.password` and `spring.mail.properties.*` | SMTP server. The host defaults to `localhost`. |
| `server.servlet.session.cookie.secure=true` | Sends the session cookie over HTTPS only. |
| `server.request.header.forwarded.strategy=web-server` | Takes the client address from the `X-Forwarded-For` header of a reverse proxy, see below. |

## Deployment

Flyway updates the database schema on startup with the scripts in `src/main/resources/db/migration` that have not been
applied yet, and records them in the table `flyway_schema_history`. A database that Hibernate created before the scripts
were introduced is taken to be at version 1, and is updated from there. Back up the database before deploying a new
version.

With `spring.jpa.hibernate.ddl-auto=validate` the application does not start if the schema does not fit the entities.
Replace the value `update` of earlier versions, as Hibernate would otherwise still change the schema on its own.

When moving the database to another server, create it with the collation of its tables, for example with
`CREATE DATABASE abstracts CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci`. The default differs between the versions of
MariaDB, and new tables cannot refer to tables with another collation.

Check the production `application.properties` before starting a new version:

- `app.admins` is set, and every listed address has an account. Without it the site has no admins.
- `app.url` is the public URL of the site.
- `app.signing-key` is a random secret, for example from `openssl rand -hex 32`, so that the links to reset passwords and
  confirm mail addresses still work after a restart. Several instances behind one address need the same key.
- The `spring.mail.*` settings point to the SMTP server, and `app.mail.mock` is not `true`.
- `server.servlet.session.cookie.secure=true` if the site is served over HTTPS.
- `server.request.header.forwarded.strategy=web-server` if the site runs behind a reverse proxy that sets
  `X-Forwarded-For`. Failed logins are limited by account and client address, and without the setting all clients share
  the address of the proxy. The header is used only from proxies in private networks, see
  `server.tomcat.remoteip.internal-proxies`.
- `app.read-only=true` while the site should only show published information.
- The directories of `app.path.banners` and `app.path.figures` are writable by the application.

### Running with Docker

GitHub Actions publishes the application as an image for `linux/amd64` with Java 21, without shell and package manager:

| Tag of `ghcr.io/neuroinformatics/jnode-abstracts` | Content |
| --- | --- |
| `latest` | The newest commit on `main` that passed all tests. |
| `<date>-<commit>` | The same image under a name that stays, to go back to it. |
| `<version>` | A release, from the Git tag `v<version>`. |

Every merge into `main` is published, so merge only what is ready for production. Every night, GitHub Actions also builds
`latest` again if updates were merged automatically or the base image has changed. GitHub stops this check after 60 days
without activity in the repository, until it is enabled again on the page "Actions".

The container runs as the user 65532 and needs these mounts. It works with a read-only file system and without
capabilities, if `/tmp` is a `tmpfs`:

| Path in the container | Content |
| --- | --- |
| `/etc/abstracts/application.properties` | The settings, readable for the user 65532. See `deploy/application.properties.example`. |
| `/var/lib/abstracts` | The directories `banners` and `figures`, writable for the user 65532. |

Some settings differ from the example if the container has a network of its own:

- Leave out `server.address`, as the application has to listen on the address of the container. Publish the port only for
  the reverse proxy on the same host, e.g. `127.0.0.1:8080:8080`.
- `localhost` is the container itself. Use the names of the other containers or hosts in `spring.datasource.url` and
  `spring.mail.host`.

Set Java options with the variable `JAVA_TOOL_OPTIONS`, e.g. `-Xmx1g`. A new image may contain changes of the database
schema, which are applied when it starts and stay after going back to an older image. Back up the database before every
update, also before automatic ones.

To build the image from the working tree, run `./mvnw clean package` and `docker build -t abstracts .`.

### Running as a systemd service

`deploy/` contains templates of the unit and of the production settings. They fit RHEL and its rebuilds (AlmaLinux, Rocky
Linux) from version 9 as well as Debian and Ubuntu, and use these places:

| Path | Content |
| --- | --- |
| `/opt/abstracts/abstracts.jar` | The application. |
| `/etc/abstracts/application.properties` | The settings, including passwords. |
| `/var/lib/abstracts` | The directories `banners` and `figures`. |

Install Java 17 or later as root. RHEL 10 has only Java 21, which RHEL 9 has, too:

```sh
# RHEL, AlmaLinux, Rocky Linux
dnf install java-21-openjdk-headless
# Debian, Ubuntu (Debian 12: openjdk-17-jre-headless)
apt install openjdk-21-jre-headless

java -version  # if it shows an older version, choose the new one with "alternatives --config java"
               # (Debian, Ubuntu: "update-alternatives --config java")
```

Install the service as root:

```sh
useradd --system --home-dir /var/lib/abstracts --shell /usr/sbin/nologin abstracts
install -d /opt/abstracts /etc/abstracts
install -m 644 target/abstracts-<version>.jar /opt/abstracts/abstracts.jar
install -m 640 -g abstracts deploy/application.properties.example /etc/abstracts/application.properties
install -m 644 deploy/abstracts.service /etc/systemd/system/abstracts.service
```

Edit `/etc/abstracts/application.properties`. When moving an existing installation, stop it and copy its files:

```sh
install -d -m 750 -o abstracts -g abstracts /var/lib/abstracts
cp -r <old directory>/banners <old directory>/figures /var/lib/abstracts/
chown -R abstracts:abstracts /var/lib/abstracts
```

Then start the service and follow its log:

```sh
systemctl daemon-reload
systemctl enable --now abstracts
journalctl -u abstracts -f
```

To deploy a new version, back up the database, stop the service, replace the jar and start the service again. Do not
replace the jar while the application is running. Set Java options or other changes of the unit with
`systemctl edit abstracts`, for example `Environment=JAVA_OPTS=-Xmx1g` in the section `[Service]`.

### Running behind Apache httpd

`deploy/httpd-abstracts.conf` is a template for Apache httpd 2.4 on the same host. It redirects HTTP to HTTPS and
forwards the requests to the application on port 8080. It fits the settings in `deploy/application.properties.example`.

Set the host name and the certificate files in the copy of the template before checking and loading it.

On RHEL, AlmaLinux and Rocky Linux:

```sh
dnf install httpd mod_ssl
install -m 644 deploy/httpd-abstracts.conf /etc/httpd/conf.d/abstracts.conf
# edit /etc/httpd/conf.d/abstracts.conf

# SELinux: allow httpd to connect to the application, and label certificate files moved from elsewhere
setsebool -P httpd_can_network_connect on
restorecon -Rv /etc/pki/tls

# firewalld: open HTTP and HTTPS, but not the port of the application
firewall-cmd --permanent --add-service=http --add-service=https
firewall-cmd --reload

apachectl configtest
systemctl enable --now httpd
systemctl reload httpd
```

On Debian and Ubuntu, where certificates are usually in `/etc/ssl/certs` and `/etc/ssl/private`:

```sh
apt install apache2
install -m 644 deploy/httpd-abstracts.conf /etc/apache2/sites-available/abstracts.conf
# edit /etc/apache2/sites-available/abstracts.conf

a2enmod ssl proxy proxy_http headers
a2ensite abstracts
apachectl configtest
systemctl restart apache2
```

### Times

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
scripts/        build helpers, e.g. copying MathJax so that the site serves it itself
```

## Acknowledgements

This system is based on the design of [GCA-Web](https://github.com/G-Node/GCA-Web) by the German Neuroinformatics Node
(G-Node), including its data model and review workflow. We thank the G-Node for developing GCA-Web and making it
available under an open source license.

## License

This project is licensed under the MIT License, see [LICENSE](LICENSE).
