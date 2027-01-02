# Deployment

The application runs in a container or directly on a host. Both ways need a MariaDB or MySQL database and a reverse proxy
that serves HTTPS, and use the same settings:

- [Before starting a new version](#before-starting-a-new-version): settings and database, for both ways
- [Deploying with Docker](#deploying-with-docker)
- [Deploying directly on a host](#deploying-directly-on-a-host): jar and systemd
- [Reverse proxy with Apache httpd](#reverse-proxy-with-apache-httpd), for both ways

This directory contains the templates. Run the commands as root in the root directory of the repository. All settings are
described under [Configuration](../README.md#configuration).

## Before starting a new version

### Settings

Check the production `application.properties`:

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

### Database

Flyway updates the database schema on startup with the scripts in `src/main/resources/db/migration` that have not been
applied yet, and records them in the table `flyway_schema_history`. A database that Hibernate created before the scripts
were introduced is taken to be at version 1, and is updated from there. Back up the database before deploying a new
version.

With `spring.jpa.hibernate.ddl-auto=validate` the application does not start if the schema does not fit the entities.
Replace the value `update` of earlier versions, as Hibernate would otherwise still change the schema on its own.

When moving the database to another server, create it with the collation of its tables, for example with
`CREATE DATABASE abstracts CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci`. The default differs between the versions of
MariaDB, and new tables cannot refer to tables with another collation.

## Deploying with Docker

### Image

GitHub Actions publishes the application as an image for `linux/amd64` with Java 21, without shell and package manager:

| Tag of `ghcr.io/neuroinformatics/jnode-abstracts` | Content |
| --- | --- |
| `latest` | The newest commit on `main` that passed all tests. |
| `<date>-<commit>` | The same image under a name that stays, to go back to it. |
| `<version>` | A release, from the Git tag `v<version>`. |

Every merge into `main` is published, so merge only what is ready for production. Every night, GitHub Actions also builds
`latest` again if updates were merged automatically or the base image has changed. GitHub stops this check after 60 days
without activity in the repository, until it is enabled again on the page "Actions".

### Settings and directories

The container runs as the user 65532 and needs these mounts:

| Path in the container | Content |
| --- | --- |
| `/etc/abstracts/application.properties` | The settings, readable for the user of the container. |
| `/var/lib/abstracts` | The directories `banners` and `figures`, writable for the user of the container. |

Create them on the host, for example in the same places:

```sh
install -d /etc/abstracts
install -m 640 -g 65532 deploy/application.properties.example /etc/abstracts/application.properties
install -d -m 750 -o 65532 -g 65532 /var/lib/abstracts /var/lib/abstracts/banners /var/lib/abstracts/figures
```

To use files that belong to another account of the host, start the container with `--user <uid>:<gid>` instead.

Edit `/etc/abstracts/application.properties`. Some settings differ from the template, as the container has a network of
its own:

- Remove `server.address`, as the application has to listen on the address of the container.
- `localhost` is the container itself. Use the names of the other containers or hosts in `spring.datasource.url` and
  `spring.mail.host`.

### Starting and updating

Start the container in the network of the database, here `abstracts`, and follow its log:

```sh
docker run --detach --name abstracts --restart unless-stopped \
  --network abstracts --publish 127.0.0.1:8080:8080 \
  --volume /etc/abstracts:/etc/abstracts:ro --volume /var/lib/abstracts:/var/lib/abstracts \
  --read-only --tmpfs /tmp --cap-drop ALL --security-opt no-new-privileges \
  ghcr.io/neuroinformatics/jnode-abstracts:latest
docker logs --follow abstracts
```

The port is published only for a reverse proxy on the same host. Set Java options with
`--env JAVA_TOOL_OPTIONS=-Xmx1g`.

To deploy a new version, back up the database, get the image and remove the old container, and run the command above
again:

```sh
docker pull ghcr.io/neuroinformatics/jnode-abstracts:latest
docker stop abstracts
docker rm abstracts
```

A new image may contain changes of the database schema, which are applied when it starts and stay after going back to an
older image. Back up the database before every update, also before automatic ones.

## Deploying directly on a host

### Places

The application runs as a systemd service. The templates of the unit and of the settings fit RHEL and its rebuilds
(AlmaLinux, Rocky Linux) from version 9 as well as Debian and Ubuntu, and use these places:

| Path | Content |
| --- | --- |
| `/opt/abstracts/abstracts.jar` | The application. |
| `/etc/abstracts/application.properties` | The settings, including passwords. |
| `/var/lib/abstracts` | The directories `banners` and `figures`. |

### Installing

Install Java 17 or later. RHEL 10 has only Java 21, which RHEL 9 has, too:

```sh
# RHEL, AlmaLinux, Rocky Linux
dnf install java-21-openjdk-headless
# Debian, Ubuntu (Debian 12: openjdk-17-jre-headless)
apt install openjdk-21-jre-headless

java -version  # if it shows an older version, choose the new one with "alternatives --config java"
               # (Debian, Ubuntu: "update-alternatives --config java")
```

Build the jar with `./mvnw clean package`, and install the service:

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

### Starting and updating

Start the service and follow its log:

```sh
systemctl daemon-reload
systemctl enable --now abstracts
journalctl -u abstracts -f
```

To deploy a new version, back up the database, stop the service, replace the jar and start the service again. Do not
replace the jar while the application is running. Set Java options or other changes of the unit with
`systemctl edit abstracts`, for example `Environment=JAVA_OPTS=-Xmx1g` in the section `[Service]`.

## Reverse proxy with Apache httpd

[httpd-abstracts.conf](httpd-abstracts.conf) is a template for Apache httpd 2.4 on the same host. It redirects HTTP to
HTTPS and forwards the requests to the application on port 8080. It fits both ways of deployment and the settings in
[application.properties.example](application.properties.example).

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
