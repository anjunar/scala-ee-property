# Releasing Scala EE Property

For the owner: the steps that publish a release to Maven Central. They follow Scala EE Reflection's
(`docs/guide/release.md` there) and the owner's other repositories under `com.anjunar`. Nothing in the build publishes
by itself, and nothing here runs without the owner's credentials and key. No session signs, uploads, tags or pushes.

The owner's plan (2026-12-05): the Scala EE family is published to Maven Central **together, once every member is at
1.0**. The first wave, Reflection 1.0.1 and this project's 1.0.0 among it, is on Maven Central since 2026-12-08; CI
takes Reflection from there and compares the API with the last release (`SCALA_EE_API_BASELINE` in the workflow).

## 1. What the build has

| Item | Where |
|---|---|
| One version for every published artifact: a snapshot between releases; a release commit sets the release version and is tagged `v<version>`, the commit after it the next snapshot | `version.sbt` |
| The published artifacts: the core (`scala-ee-property`), the path artifact (`scala-ee-property-path`) and the engine (`scala-ee-property-resolution`), each for the JVM and Scala.js, and the JavaFX bridge (`scala-ee-property-javafx`, JVM only); they ship together (Q-P60, Q-P66 as revised on 2026-12-05). The bridge's POM names `javafx-base` as provided without a platform classifier: the application brings its own. The Scala Native rows are not published (Q-P57). From 1.0.0 also the Property Policy and its conformance kit (`scala-ee-property-policy`, `scala-ee-property-policy-testkit`, JVM and Scala.js), which Scala EE JSON Mapper's policy bridge needs. From 1.1 also the policy's CDI module (`scala-ee-property-policy-cdi`, JVM and Scala.js; policy 11.4), on Scala EE CDI 1.0.0 | `publishedProjects` in `build.sbt` |
| One command for all of them | `publishAllLocal` (into the local Ivy repository) and `publishAllSigned` (signed, into `target/sona-staging`) |
| POM metadata: description, home page, SCM (`https://github.com/anjunar/scala-ee-property`), developer (`anjunar`, no e-mail address), licence MIT, `versionScheme := "early-semver"`, no repositories | `build.sbt`, `ThisBuild / ...` |
| The licence: MIT, the owner's choice for every member of the family (2026-12-05) | `LICENSE`, `ThisBuild / licenses` |
| Signing: `sbt-pgp` 2.4.0 with the GnuPG of `GPG_COMMAND`, else `C:/Program Files/GnuPG/bin/gpg.exe`, else `gpg` | `project/plugins.sbt`, `build.sbt` |
| Staging: `publishTo` is sbt's `localStaging` (`target/sona-staging`) for releases, Central's snapshot repository for snapshots | `build.sbt` |
| The upload: zips `target/sona-staging`, uploads it to the Central Portal API, waits for its state; refuses snapshots and a checkout other than the clean tag `v<version>` | `scripts/publish-central.ps1`, ported from Reflection |
| The API check against a release: `SCALA_EE_API_BASELINE=<release>` makes `apiCheck` compare the core, the path artifact, the engine and the bridge with it (Q-P48) | `project/ApiCheck.scala`, `.github/workflows/ci.yml` |

What the owner already has for Reflection serves here as well: the verified namespace `com.anjunar` in the Central
Portal, the Portal user token (`SONATYPE_CENTRAL_USERNAME` and `SONATYPE_CENTRAL_PASSWORD`, or
`~/.sbt/sonatype_central_credentials`; never committed, the repository is public) and the GPG key.

## 2. Before the release

1. Reflection 1.0.1 on Maven Central (published by the owner with the rest of the family). Once it is there, the CI
   workflow's checkout of Reflection and its publish step can go: Coursier resolves 1.0.1 from Central. Reflection's
   fix after its tag (`0f3c37d`) is released as Reflection 1.0.1 together with 1.0.0 (decided by the owner on
   2026-12-08), and every member of the family moves to 1.0.1 at once, so that no application mixes two Reflection
   releases. **Done on 2026-12-08 against the snapshot:** `reflectionV` in `build.sbt` and the plug-in in
   `project/plugins.sbt` name `1.0.1-SNAPSHOT`, CI builds Reflection from `510ca35` (version 1.0.1-SNAPSHOT); on it
   the README's checks and the policy's (`policyForbiddenApiCheck`, its suites, `policyCheck`) passed with Scala 3.9.0,
   every test suite with 3.10.1, and `publishAllLocal` with the policy and its kit published the snapshot again. Left
   for the release: once Reflection's release commit sets 1.0.1, both drop `-SNAPSHOT` (no other change).
2. The full verification green with Scala 3.9.0 and 3.10.1 (the README's list of checks) and CI green.

## 3. Releasing 1.0.0

**The release commit**, on `master`, when the owner asks for it:

1. `version.sbt`: `ThisBuild / version := "1.0.0"`; `CHANGELOG.md`'s heading `1.0.0` with the date.
2. Commit as "Release 1.0.0" and tag that commit `v1.0.0` (annotated).
3. The next commit sets `version.sbt` to the next snapshot (`1.0.1-SNAPSHOT` or `1.1.0-SNAPSHOT`) and
   `SCALA_EE_API_BASELINE` in the workflow to `1.0.0`, which puts the API freeze in force for all four artifacts. Done
   for 1.0.0 on 2026-12-08, after its publication (`master` and `1.0.x`).

**Publishing** (the owner), from PowerShell and a clean checkout of the tag:

```powershell
git checkout v1.0.0
```

```powershell
sbt --server -batch "clean; publishAllSigned"
```

Inspect `target/sona-staging` (every artifact with `.jar`, `-sources.jar`, `-javadoc.jar`, `.pom` and an `.asc` per
file; the POM with licence, SCM and developer), then

```powershell
pwsh -File scripts/publish-central.ps1 -SkipPublishSigned -PublishingType USER_MANAGED
```

and publish the deployment in the Portal's web interface. Central may stay in PUBLISHING longer than the script polls;
a timeout is not a failed release, so check the deployment's state and never upload twice.

## 4. Later releases

Patch or minor: the same steps; `apiCheck` must pass against the last release, or the release is a major one (Q-P48).
`CHANGELOG.md` gets a section per release before the tag.

## 1.1.0, released on 2026-12-13

The twelve members of the family were published together, on the owner's word: in a release clone the branch `1.1.x`,
the release commit and the tag `v1.1.0`, the signed bundle from that tag, the upload as `USER_MANAGED`, and the Portal's
release of each member after the ones it depends on. Every sibling and plug-in is named at 1.1.0. `1.1.x` goes on as
1.1.1-SNAPSHOT and `master` as 1.2.0-SNAPSHOT, both on the siblings' releases from Maven Central; the API is compared with 1.1.0 from here on.
