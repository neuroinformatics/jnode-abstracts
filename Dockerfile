# Image of the packaged application, needs target/abstracts-<version>.jar. See "Deploying with Docker" in
# deploy/README.md.

# without shell and package manager, built again when it changes (see .github/workflows/refresh-image.yml)
FROM gcr.io/distroless/java21-debian13:nonroot

COPY target/abstracts-*.jar /app/abstracts.jar

# relative paths in the settings start here, e.g. ./banners and ./figures
WORKDIR /var/lib/abstracts

ENTRYPOINT ["/usr/bin/java", "-jar", "/app/abstracts.jar"]
# the start fails if the file is missing, instead of using the in-memory database
CMD ["--spring.config.additional-location=file:/etc/abstracts/application.properties"]
