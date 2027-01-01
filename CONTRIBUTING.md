# Contributing to Qloq

Thank you for your interest in contributing to Qloq! By participating in this repository, you agree to abide by the [Code of Conduct](CODE_OF_CONDUCT.md).

## Opening Issues

Blank issues are disabled; please use the provided templates under `.github/ISSUE_TEMPLATE/`:

- **Bug Reports:** Use `bug-report.yml` and include reproduction steps, app version, Android version, and device model. Please do not submit AI-generated issues.
- **Feature Requests:** Use `feature-request.yml` to describe the feature, usage scenario, and any alternatives considered.
- **Security Issues:** Do **not** file a public issue. Follow [SECURITY.md](SECURITY.md) to open a private GitHub Security Advisory.

## Local Development Setup

### Prerequisites

- Android Studio (recent stable release)
- **JDK 21** (CI uses JetBrains Runtime 21; Gradle daemon toolchain is configured for JDK 25 via `gradle/gradle-daemon-jvm.properties`)
- **Node 22** and **pnpm 11** (required for `:web:buildWebUi`)
- Android SDK with **`compileSdk 37` (minor API level 2)** and **`minSdk 26`**

### Building Locally

1. Clone the repository:
   ```bash
   git clone https://github.com/esnihil/qloq.git
   cd qloq
   ```
2. Install web UI dependencies (required for `:web:buildWebUi`):
   ```bash
   cd web-ui
   pnpm install --frozen-lockfile
   cd ..
   ```
3. Open the project in Android Studio and let Gradle sync, or build from the command line:
   ```bash
   ./gradlew :app:assembleGithubDebug
   ```

## Verification Before Opening a PR

Run the same checks CI executes before submitting a pull request:

```bash
./gradlew spotlessCheck --console=plain
./gradlew :ai:test :speech:test :mediagen:test :search:test :document:test :oauth:test :ui:test :common:test :app:testGithubDebugUnitTest --console=plain
./gradlew :app:assembleGithubDebug --console=plain
```

You can run `./gradlew spotlessApply` to auto-format Kotlin files changed relative to `origin/main`.

## Licensing & Attribution (AGPL-3.0)

Qloq is licensed under the **GNU Affero General Public License v3.0 (AGPL-3.0)** and is an independently maintained snapshot derivative of [RikkaHub](https://github.com/rikkahub/rikkahub) (`v3.4.1`, commit `52656fa1ff48e21381214b8e43e760e5a53d446d`).

- By submitting a contribution, you agree that your work will be licensed under AGPL-3.0.
- Keep `LICENSE` and `NOTICE` intact at the repository root.
- Preserve existing upstream copyright headers and attribution notices when editing derivative files.
- Update the in-app Open-Source Licenses screen (`OpenSourceLicensesPage`) whenever adding or updating major third-party dependencies or attribution notices.
