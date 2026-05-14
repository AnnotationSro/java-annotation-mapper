# Build, profiles and release

## Maven profiles

| Profile                                  | Default?                | Purpose                                                                                                  |
|------------------------------------------|-------------------------|----------------------------------------------------------------------------------------------------------|
| `jdk11`                                  | ✔ (active by default)   | source/target = 11; adds `java-jdk11plus` sources.                                                       |
| `jdk8`                                   | ✘                       | source/target = 8; adds `java-jdk8` sources; adds `jdk.tools` dependency; sets `version-variant=-jdk8`.  |
| `run-jam-tests`                          | ✘                       | Activates the `jam-tests` module and its submodules.                                                     |
| `release`                                | ✘                       | Turns off `maven.deploy.skip`, javadoc/source skip; enables GPG (`gpg.skip.new=false`).                  |
| `old-gpg`                                | ✘                       | Uses the legacy GPG `sign-artifacts-old-compatibility` execution.                                        |
| `run-jam-custom-module-for-debug-test`   | ✘                       | Placeholder for an internal debug module (`jam-processor-debug-test`, gitignored).                       |

Deploy is disabled by default via `<maven.deploy.skip>true</maven.deploy.skip>` in the parent
`pom.xml`. The `release` profile enables both GPG and deploy/javadoc/source.

## Local builds

```bash
# JDK 11+ build (default profile)
mvn clean install

# JDK 8 build
mvn clean install -Pjdk8,-jdk11

# Build including tests
mvn clean test -Prun-jam-tests          # stays in jdk11
mvn clean test -Pjdk8,-jdk11,run-jam-tests

# Release build (requires the GPG passphrase)
mvn -Prelease clean deploy -Dgpg.passphrase=...
```

> `version-variant` is `-jdk8` in the `jdk8` profile and empty in `jdk11`. Thanks to
> `flatten-maven-plugin` running in `resolveCiFriendliesOnly` mode the parent version
> `${jam.version}` works inside `<parent>` blocks of the modules. The plugin runs in the
> `process-resources` phase and generates `.flattened-pom.xml` (gitignored).

## Plugin management (root)

| Plugin                                        | Version     | Purpose                                                               |
|-----------------------------------------------|-------------|-----------------------------------------------------------------------|
| `maven-compiler-plugin`                       | 3.10.1      | `useIncrementalCompilation=false`, `showWarnings`, `showDeprecation`. |
| `maven-source-plugin`                         | 3.2.1       | Source JAR (skip when release=false).                                 |
| `maven-javadoc-plugin`                        | 3.4.1       | Javadoc JAR.                                                          |
| `maven-gpg-plugin`                            | 3.2.8       | Signs release artifacts.                                              |
| `maven-deploy-plugin`                         | 3.1.4       | Deploys to Nexus.                                                     |
| `maven-surefire-plugin` / `failsafe`          | 3.0.0-M3    | Test execution (`junit-jupiter-api` 5.8.1).                           |
| `buildnumber-maven-plugin`                    | 1.3         | Injects `build.datetime`, `build.hash`, `build.branch`.               |
| `flatten-maven-plugin`                        | 1.1.0       | CI-friendly version resolution.                                       |
| `build-helper-maven-plugin`                   | 3.0.0       | Adds alternative `src/main/java-jdkX` source roots.                   |
| `nexus-staging-maven-plugin`                  | 1.7.0       | (Currently commented out, kept in case OSSRH staging is needed.)      |

## Distribution

Active `distributionManagement`:

```xml
<repository>
  <id>annotation-releases</id>
  <url>https://nexus.annotation.sk/content/repositories/annotation-releases</url>
</repository>
<snapshotRepository>
  <id>annotation-snapshots</id>
  <url>https://nexus.annotation.sk/content/repositories/annotation-snapshots</url>
</snapshotRepository>
```

OSSRH (Maven Central) deploy is commented out in `pom.xml` – the configuration is ready, but
publishing currently goes only to the company Nexus.

## Jenkins pipeline

`Jenkinsfile` defines:

1. Per-JDK test stages (8, 11, 17, 21, 25).
2. Deploy stages for JDK 8 and JDK 11 (publishing the `…-jdk8` and non-suffix variants).
3. Shared post-cleanup and JUnit XML reporting.
4. Trigger `pollSCM 'H H * * *'` (once per day).
5. Timeout 5 minutes, last 10 builds kept, `disableConcurrentBuilds`.

For JDK 17/21/25 there is **deliberately no separate deploy stage** – the resulting artifact is
identical to the JDK 11 build (`module-info` and API are the same), the stages only verify that
compilation and tests still pass.

## Manual release steps

1. Bump the version (`jam.version` in the parent `pom.xml`) from `-SNAPSHOT` to a release version.
2. `mvn -Prelease,jdk11 clean deploy`.
3. `mvn -Prelease,jdk8,-jdk11 clean deploy`.
4. Tag (`git tag release-<version>` – `tagNameFormat` is in the commented-out `maven-release-plugin`).
5. Bump the version to the next `-SNAPSHOT` (`next dev …`).
