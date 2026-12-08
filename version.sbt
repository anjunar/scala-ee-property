// The version of every published artifact (1.0, Q-P60: the core, the path artifact and the engine ship together). A
// snapshot until the release commit, which sets the release version and is tagged v<version> (docs/release.md);
// scripts/publish-central.ps1 reads it.
ThisBuild / version := "1.1.0-SNAPSHOT"
