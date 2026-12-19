# IronPulse Agent Instructions

## IronPulse Internal Development and Publishing Rules

This repository is the private internal IronPulse development repository. The rules below are
mandatory for every agent and every task in this working directory.

### Source of truth

- The currently opened working directory
  (`A:\Projects\Active\IronPulse\Internal`) is the only development source of truth.
- Make all code, test, build and documentation changes in this directory.
- `A:\Projects\Active\IronPulse\GithubRelease` is the local public-release workspace. It also
  contains local files that Git ignores and a plain clone does not have, including signing material
  and other secrets. Never use it for development, never commit or print those secrets, and never
  push internal-only commits or tags from it.
- After every public release, sync `GithubRelease` to the released public commit and preserve all
  untracked/ignored files. The sync is a release step, not a development step.
- Never move or replace the working directory with a different project copy.

### Git remotes

- `origin` → `https://github.com/JuggyBob/IronPulse.git` — the public release repository.
- `internal` → `https://github.com/JuggyBob/IronPulse-internal.git` — the private internal repository.
- Never delete or repoint `origin`.
- Do not force-push to either remote.

### Internal development workflow

- Commit internal development changes in this working directory.
- Push internal work only to the `internal` remote (`JuggyBob/IronPulse-internal`).
- Do not push internal-only commits, branches or tags to `origin` unless the user explicitly requests
  a public release.
- Public releases are a separate operation and require an explicit instruction from the user.
- Never publish internal-only code, release notes, debug builds or tags to the public repository by
  accident.

### Public release sync

- After every public release, sync `GithubRelease` to the released public commit.
- Preserve all untracked and ignored files, including `local.properties`, keystores, `.env` files
  and release artifacts. Do not use a destructive mirror or `git clean` in this directory.
- Verify its tracked tree is clean, its HEAD matches the released public commit, and no internal-only
  commit or tag is present.
- Never push internal-only commits or tags from `GithubRelease` to `origin`.

### Debug builds and internal releases

- Debug APKs intended for testing are published as **prereleases** in
  `JuggyBob/IronPulse-internal`.
- Build with the project's existing Gradle configuration, normally:
  - `gradlew.bat assembleDebug`
  - `gradlew.bat testDebugUnitTest`
- Verify the APK's application id, `versionName` and `versionCode` before publishing it.
- Attach only the debug APK to an internal prerelease. Do not attach backups, keystores, signing
  material, environment files or unrelated archives.
- Never build or publish a release APK as part of an ordinary internal task.

### Secrets and signing material

- Never access, print, copy or commit signing passwords, keystores, API keys, access tokens or other
  private credentials during ordinary debug builds.
- Debug builds use the project's existing debug configuration and must not require release signing
  secrets.
- Keep `local.properties`, `.env`, keystores and all other local configuration out of Git.

### Verification

Before reporting an internal publish as complete, verify:

1. The private repository is still private.
2. The current branch was pushed to `internal` without force.
3. The debug APK exists, matches the expected version, and was attached to the internal prerelease.
4. The public `origin` remote and the `GithubRelease` directory were not modified (internal
   publishes only; a public release syncs `GithubRelease` as described above).
5. No internal work was pushed to the public repository.
