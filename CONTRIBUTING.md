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
- **JDK 17+**
- Android SDK with **`compileSdk 37`** and **`minSdk 26`**

### Building Locally

1. Clone the repository:
   ```bash
   git clone https://github.com/esnihil/qloq.git
   cd qloq
   ```
2. Open the project in Android Studio and let Gradle sync, or build from the command line:
   ```bash
   ./gradlew :app:assembleGithubDebug
   ```

## Verification Before Opening a PR

Run the relevant checks locally before submitting a pull request:

```bash
./gradlew :mediagen:test
./gradlew :app:assembleGithubDebug
./gradlew spotlessCheck
```

If you modify `:ai` protocol, provider, or agent code, also run `./gradlew :ai:test`. You can run `./gradlew spotlessApply` to auto-format Kotlin files changed relative to `origin/master`.

## Licensing & Attribution (AGPL-3.0)

Qloq is licensed under the **GNU Affero General Public License v3.0 (AGPL-3.0)** and is a derivative work of [RikkaHub](https://github.com/re-ovo/rikkahub).

- By submitting a contribution, you agree that your work will be licensed under AGPL-3.0.
- Keep `LICENSE` and `NOTICE` intact at the repository root.
- Preserve existing upstream copyright headers and attribution notices when editing derivative files.
- Update the in-app Open-Source Licenses screen (`OpenSourceLicensesPage`) whenever adding or updating major third-party dependencies or attribution notices.
