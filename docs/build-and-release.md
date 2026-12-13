# Build, profiles and release

## Maven profiles

| Profile                                  | Default?                | Purpose                                                                                                  |
|------------------------------------------|-------------------------|----------------------------------------------------------------------------------------------------------|
| `jdk11`                                  | ✔ (active by default)   | source/target = 11; adds `java-jdk11plus` sources.                                                       |
| `jdk8`                                   | ✘                       | source/target = 8; adds `java-jdk8` sources; sets `version-variant=-jdk8`.                               |
| `run-jam-tests`                          | ✘                       | Activates the `jam-tests` module and its submodules.                                                     |
| `coverage`                               | ✘                       | JaCoCo coverage; with `run-jam-tests` adds the `jam-tests-coverage` report module.                       |
| `publish`                                | ✘                       | Turns off `maven.deploy.skip`, javadoc/source skip. No GPG signature.                                    |
| `sign`                                   | ✘                       | Enables GPG signing (`gpg.skip.new=false`); combine with `publish` for a release.                        |
| `old-gpg`                                | ✘                       | Alternative to `sign`: uses the legacy GPG `sign-artifacts-old-compatibility` execution.                 |
| `run-jam-custom-module-for-debug-test`   | ✘                       | Placeholder for an internal debug module (`jam-processor-debug-test`, gitignored).                       |

Deploy is disabled by default via `<maven.deploy.skip>true</maven.deploy.skip>` in the parent
`pom.xml`. The `publish` profile enables deploy/javadoc/source, the separate `sign` profile enables
GPG signing – a release needs both (`-Ppublish,sign`). The deploy target comes from the
`jam-deploy` profile in `settings.xml` (not in `pom.xml`, see [Distribution](#distribution)).

## Local builds

```bash
# JDK 11+ build (default profile)
mvn clean install

# JDK 8 build
mvn clean install -Pjdk8,-jdk11

# Build including tests
mvn clean test -Prun-jam-tests          # stays in jdk11
mvn clean test -Pjdk8,-jdk11,run-jam-tests

# Tests + coverage report (jam-tests/jam-tests-coverage/target/site/jacoco-aggregate/index.html)
./mvnw clean verify -P-jdk8,jdk11,run-jam-tests,coverage

```

> `version-variant` is `-jdk8` in the `jdk8` profile and empty in `jdk11`. Thanks to
> `flatten-maven-plugin` running in `resolveCiFriendliesOnly` mode the parent version
> `${jam.version}` works inside `<parent>` blocks of the modules. The plugin runs in the
> `process-resources` phase and generates `.flattened-pom.xml` (gitignored).


### Releases 

1) REMOVE SNAPSHOT in version: <jam.version>0.9.22${version-variant}-SNAPSHOT</jam.version>

2) Build JDK8
```bash
sdk use java 8.0.462-zulu
sdk use maven 3.9.6
# Release build (requires the GPG passphrase)
mvn -Pjdk8,-jdk11,publish,sign,jam-deploy clean deploy
```

3) Build JDK11
```bash
sdk use java 11.0.29-zulu
sdk use maven 3.9.6
# Release build (requires the GPG passphrase)
mvn -P-jdk8,jdk11,publish,sign,jam-deploy clean deploy
```

4) ADD NEXT SNAPSHOT in version: <jam.version>0.9.23${version-variant}-SNAPSHOT</jam.version>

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

The root `pom.xml` has **no `distributionManagement`** – the company repository URLs are kept out
of the repository. `maven-deploy-plugin` takes the targets from the `altReleaseDeploymentRepository`
and `altSnapshotDeploymentRepository` properties (`id::url`), defined in `~/.m2/settings.xml` of
the Jenkins agent (and of anyone deploying locally), in the `jam-deploy` profile:

```xml
<settings>
  <servers>
    <server><id>company-releases</id><username>…</username><password>…</password></server>
    <server><id>company-snapshots</id><username>…</username><password>…</password></server>
  </servers>
  <profiles>
    <profile>
      <id>jam-deploy</id>
      <properties>
        <altReleaseDeploymentRepository>company-releases::https://nexus.example.com/repository/releases</altReleaseDeploymentRepository>
        <altSnapshotDeploymentRepository>company-snapshots::https://nexus.example.com/repository/snapshots</altSnapshotDeploymentRepository>
      </properties>
    </profile>
  </profiles>
</settings>
```

The profile is not active by default – Jenkins activates it explicitly in the deploy stages
(`-Pjam-deploy` together with `publish`), so other builds never see the company repository. The ids
must match the `<server>` entries holding the credentials. Without the profile
`mvn deploy -Ppublish` fails with "repository element was not specified"; builds without
`-Ppublish` are unaffected (`maven.deploy.skip=true`).

OSSRH (Maven Central) deploy is commented out in `pom.xml` – the configuration is ready, but
publishing currently goes only to the company Nexus.

## Maven Wrapper

`mvnw` / `mvnw.cmd` (`.mvn/wrapper/maven-wrapper.properties`) pin Maven **3.9.6**, the same version
as the Jenkins pipeline. GitHub Actions always builds through the wrapper.

## Code coverage

The `coverage` profile (root `pom.xml`) runs the JaCoCo agent twice per module:

1. `prepare-agent` → `${argLine}` for surefire (`target/jacoco.exec`) – covers `jam-common` runtime
   code and the processor unit tests in `jam-processor` (in-process `JamTestCompiler`).
2. `prepare-compile-agent` → `${jacoco.compileAgent}` (`target/jacoco-compile.exec`). The processor
   does most of its work **inside javac** while `jam-tests-*` are compiled, which surefire never
   sees. The `coverage` profile in `jam-tests/pom.xml` therefore forks javac
   (`<fork>true</fork>`) and passes the agent as `-J-javaagent:…`.

`jam-tests/jam-tests-coverage` (enabled only by `-Pcoverage`) runs `report-aggregate` and writes
HTML, XML and CSV:

- **Reported code:** `jam-processor` and `jam-common` without `sk.annotation.library.jam.annotations`
  (no logic). Compile-scope dependencies of the module.
- **Execution data only:** `jam-tests-*` are test-scope dependencies – their `*.exec` files are
  read, their classes (examples, generated mappers) are never reported.

Known gap: in `jam-tests-kotlin` the processor runs through **kapt** inside the Maven JVM, which
has no JaCoCo agent, so the processor code executed by kapt is not counted.

### Coverage across JDKs

CI measures coverage on **every JDK** of the matrix. The execution data cannot be merged by JaCoCo:
each JDK's javac produces different bytecode (verified: 89–90 of 90 processor classes differ), so
JaCoCo class IDs do not match. Reports are merged at **source line** level instead, by
`.github/scripts/jam_coverage.py` (a line is covered if any JDK covered it; branches take the best
JDK per line, an approximation). Lines are keyed by the repository path, because JaCoCo XML cannot
distinguish `src/main/java-jdk8` from `src/main/java-jdk11plus` (`JdkPackageUtils.java`):

- `summary [--baseline history.json]` – Markdown table per JDK plus *All JDKs*, optionally with the
  change against the last `master` build,
- `pages <dir>` – appends the merged result to `history.json` and writes `index.html`,
  `badge.svg` and `trend.svg` (static SVG, no JavaScript, no external service).

```bash
# Try it locally on reports copied to coverage-jdk8/, coverage-jdk11/, ...
python3 .github/scripts/jam_coverage.py summary coverage-jdk*/jacoco.xml
```

## GitHub Actions

`.github/workflows/ci.yml` – tests only, **no deploy** (deploy stays in Jenkins):

| Item          | Value                                                                                       |
|---------------|---------------------------------------------------------------------------------------------|
| Triggers      | push to `master`, every pull request, manual (`workflow_dispatch`).                          |
| Matrix        | JDK 8, 11, 17, 21, 25 (Zulu, `actions/setup-java`), runs in parallel, `fail-fast: false`.    |
| Command       | `./mvnw -B -ntp clean verify` with the same profiles as `Jenkinsfile` plus `coverage`.        |
| Test results  | `publish-test-results` job → check "Test results" + PR comment (`EnricoMi/publish-unit-test-result-action`). Skipped for PRs from forks (read-only token). |
| Coverage      | Per JDK: `coverage-jdkN` artifact (JaCoCo HTML + XML). Job `Coverage summary`: table per JDK + merged in the job summary and as a PR comment with the change against `master`. Job `Publish coverage to GitHub Pages` (`master` only): see below. |
| Dependencies  | Maven Central only – the build must not depend on the company Nexus. `~/.m2` cached with a `restore-keys` fallback (a pom change downloads only new artifacts), resolver retries 429/503 10× every 10 s, the wrapper download of Maven is retried up to 6×. |
| External services | None – coverage uses GitHub features only (job summary, PR comment, GitHub Pages).        |

### Coverage on GitHub Pages

Every push to `master` updates the `gh-pages` branch (created by the workflow on the first run):

| URL (`https://annotationsro.github.io/java-annotation-mapper/…`) | Content                                    |
|-------------------------------------------------------------------|--------------------------------------------|
| `coverage/`                                                       | Trend graph, latest table, history         |
| `coverage/trend.svg`                                              | Trend graph (embeddable as an image)       |
| `coverage/badge.svg`                                              | Badge used in `README.md`                  |
| `coverage/jdkN/`                                                  | JaCoCo HTML report of JDK N (with sources) |
| `coverage/history.json`                                           | Merged results per commit (last 500)       |

One-time GitHub setup:

1. Enable Actions for the repository (*Settings → Actions → General*).
2. After the first `master` build: *Settings → Pages → Build and deployment → Deploy from a
   branch*, branch `gh-pages`, folder `/ (root)`.
3. Optionally require the `Tests (JDK …)` checks in the `master` branch protection rules.

## Jenkins pipeline

`Jenkinsfile` defines:

1. `Checkout` – wipes the workspace, reads `jam.version` from `pom.xml`, sets the build
   description `<who> | <branch> | -Ppublish,sign,jam-deploy` (`-Ppublish,jam-deploy` or `no profile`); a release shows its
   badge from the very first step.
2. Per-JDK test stages (8, 11, 17, 21, 25); each publishes its JUnit XML.
3. Deploy stages for JDK 8 and JDK 11 (publishing the `…-jdk8` and non-suffix variants).
4. No automatic trigger (builds are started manually), timeout 15 minutes, last 50 builds kept,
   `disableConcurrentBuilds`.
5. The workspace is deleted only after a successful build; a failed one is kept for debugging
   until the next build wipes it in `Checkout`.

For JDK 17/21/25 there is **deliberately no separate deploy stage** – the resulting artifact is
identical to the JDK 11 build (`module-info` and API are the same), the stages only verify that
compilation and tests still pass.

### Parameters

| Parameter | Default | Purpose                                                                                            |
|-----------|---------|----------------------------------------------------------------------------------------------------|
| `RELEASE` | false   | Release build, see below. Always deploys with `-Ppublish,sign,jam-deploy` (GPG signed).            |
| `PUBLISH` | false   | SNAPSHOT build: deploy stages run with `-Ppublish,jam-deploy` (sources, javadoc, deploy, no GPG). |

The `sign` profile is used only by `RELEASE`. Without `-Ppublish` the deploy stages only build and install – `maven.deploy.skip=true` in the
parent `pom.xml` skips the upload.

### Release (`RELEASE=true`)

Works like `maven-release-plugin`, but both JDK variants are deployed from the same release commit.
Versions are always computed: release = current version without `-SNAPSHOT`, next = last number + 1.

1. Tests on all JDKs (on the `-SNAPSHOT` version).
2. `Prepare release` – checks that the branch in `GIT_PUSH_URL` was not moved, the tag
   `release-<version>` does not exist yet and push access works; sets `jam.version` to
   `<version>${version-variant}`, commits `release <version>` and creates the tag – **locally only**.
3. `Deploy jdk-8` and `Deploy jdk-11` with `-Ppublish,sign,jam-deploy`.
4. `Finish release` – sets `<next>${version-variant}-SNAPSHOT`, commits `next dev <next>-SNAPSHOT`
   and pushes both commits with the tag in one `git push --atomic`.

The release badge is visible during the whole build: orange with the current step, blue
"Released <version>" on success (linked to `${RELEASE_BROWSE_URL}<version>` when the optional
`RELEASE_BROWSE_URL` env var is set in Jenkins global properties), red with the failed step on failure – including
a warning when `jdk-8` was already deployed.

When a test or deploy fails nothing is pushed. If `Deploy jdk-8` succeeded and `Deploy jdk-11`
failed, the jdk8 artifacts are already in the release repository (Nexus usually refuses a redeploy)
– finish such a release manually (steps below) or use the next version.

Requirements on the Jenkins agent: SSH key with push access to
`git@github.com:AnnotationSro/java-annotation-mapper.git` and a GPG key with its passphrase
available to `maven-gpg-plugin` (e.g. `gpg.passphrase` in `settings.xml`).

## Manual release steps

1. Bump the version (`jam.version` in the parent `pom.xml`) from `-SNAPSHOT` to a release version.
2. `mvn -Ppublish,sign,jam-deploy,jdk11 clean deploy`.
3. `mvn -Ppublish,sign,jam-deploy,jdk8,-jdk11 clean deploy`.
4. Tag (`git tag release-<version>`).
5. Bump the version to the next `-SNAPSHOT` (`next dev …`).
