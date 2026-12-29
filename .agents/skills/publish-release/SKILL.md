---
name: publish-release
description: Use this skill when users request to publish a release update.
---

# Publish Release

Generate a concise changelog from git history, then push a `vX.Y.Z` tag to trigger the GitHub Releases CI workflow.

Builds and publishing are handled by `.github/workflows/release.yml`. Pushing a `vX.Y.Z` tag (for example, `v1.0.0`) triggers CI to build the signed `github` flavor APKs and create a **draft** GitHub Release containing:

- `Qloq-v<version>-arm64-v8a.apk`
- `Qloq-v<version>-universal.apk`
- `mapping-v<version>.zip`

Google Play upload is optional and runs only when `PLAY_SERVICE_ACCOUNT_JSON` is configured in repository secrets. Local APK building or manual uploading is not required.

If multiple git remotes are configured, always pass `-R esnihil/qloq` to `gh` commands and push tags to `origin`.

## Changelog Guidelines

- Review commits between the previous release tag and `HEAD`.
- Summarize user-facing changes in at most 10 bullet points; merge related bug fixes and UI tweaks.
- Avoid internal technical jargon and implementation details.
- Write one crisp sentence per bullet focused on the core user benefit. Omit minor secondary interactions or empty-state hint details.

Use this format:

```markdown
## What's Changed

- ...
- ...
```

Present the drafted changelog to the user and wait for confirmation before tagging or publishing.

## Release Workflow

1. **Verify version metadata**: Read `versionName` and `versionCode` in `app/build.gradle.kts`. Ensure `v<versionName>` does not match an existing tag and `versionCode` is incremented above the previous release. Ask the user to bump versions first if needed—do not modify version numbers unilaterally.
2. **Verify clean, pushed `HEAD`**: Confirm the working tree is clean and `HEAD` is pushed to `origin` (`git fetch origin` and verify `git status` is not ahead).
3. **Draft and confirm changelog**: Generate release notes following the guidelines above and get user approval.
4. **Create and push the tag**: Confirm with the user before pushing, as pushing triggers the release workflow.
   ```bash
   git tag v<versionName>
   git push origin v<versionName>
   ```
5. **Wait for CI**: Locate the run with `gh run list -R esnihil/qloq --workflow release.yml`, then monitor it using `gh run watch <run-id> -R esnihil/qloq --exit-status`.
   - On failure, inspect logs with `gh run view <run-id> -R esnihil/qloq --log-failed` and report the cause to the user. After fixing, rerun failed jobs with `gh run rerun <run-id> -R esnihil/qloq --failed` rather than deleting and re-creating the tag.
   - If the version check fails, confirm with the user whether to update `versionName` or re-tag.
6. **Attach release notes**: Verify the draft release includes `Qloq-v<versionName>-arm64-v8a.apk`, `Qloq-v<versionName>-universal.apk`, and `mapping-v<versionName>.zip`, then update the notes:
   ```bash
   gh release edit v<versionName> -R esnihil/qloq --notes-file <changelog-file>
   ```
7. **Publish**: After final user confirmation, publish the draft release:
   ```bash
   gh release edit v<versionName> -R esnihil/qloq --draft=false --latest
   ```
8. **Optional Google Play note**: If `PLAY_SERVICE_ACCOUNT_JSON` was configured and the Play AAB uploaded as a draft, remind the user to paste the concise release notes (500 characters max per locale) into Play Console and roll out manually.
