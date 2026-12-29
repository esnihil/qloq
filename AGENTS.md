# Repository Guidelines

## Project Overview

Qloq is a native Android LLM chat client supporting multiple AI providers, tool calling, MCP servers, workspaces, and multi-turn branching conversations. It is built with Kotlin, Jetpack Compose, and Material 3 Expressive, styled with Qloq's monochrome OLED design system.

Qloq is a derivative work of RikkaHub (`https://github.com/re-ovo/rikkahub`), licensed under the GNU Affero General Public License v3.0 (AGPL-3.0).

## Architecture & Module Boundaries

- **`:app`**: Main Android application module with UI, ViewModels, navigation, services, and persistence.
- **`:ai`**: AI SDK abstraction layer for providers (OpenAI, Google, Anthropic, etc.), streaming, tool calling, and agent protocols. Keep `:ai` protocol and agent code clean, UI-free, and isolated from app-specific presentation logic.
- **`:common`**: Shared utilities and extensions.
- **`:document`**: Document parsing module for PDF, DOCX, PPTX, and EPUB files.
- **`:material3`**: Material color utility extensions used by the app UI.
- **`:mediagen`**: Media generation abstractions and provider integrations.
- **`:oauth`**: OAuth authentication helpers.
- **`:search`**: Search SDK for multiple providers (Exa, Tavily, Zhipu, Bing, Brave, SearXNG, and others).
- **`:speech`**: Speech module for TTS and ASR implementations.
- **`:terminal`**: Terminal emulator core derived from termux-app's `terminal-emulator` (package `com.termux.terminal`, kept binary-compatible with the `terminal-view` AAR). `TerminalSession` runs over a `TerminalTransport`: local PRoot terminals use `LocalPtyTransport`, and SSH workspaces use `SshTerminalTransport`. See `terminal/README.md` for origin and local changes.
- **`:ui`**: Reusable Compose UI components that do not depend on app logic.
- **`:web`**: Embedded Ktor web server module hosting the static frontend build from `web-ui/`.
- **`:workspace`**: Sandboxed per-workspace filesystem and shell execution environment exposed to the AI as tools.

### Package Placement

- Place all **new Qloq-original UI screens and features** under `io.github.esnihil.qloq.qloq.*` (for example, `io.github.esnihil.qloq.qloq.about.OpenSourceLicensesPage`).
- Do not mix new Qloq-original UI into `:ai` or leak app-layer state into reusable library modules.

## Design Language (Monochrome OLED — Borderless Tonal Depth)

New and reworked screens follow Qloq's calm, borderless monochrome design language built on top of `MaterialExpressiveTheme` (`app/src/main/java/io/github/esnihil/qloq/ui/theme/Theme.kt`) and `QloqTokens` (`app/src/main/java/io/github/esnihil/qloq/qloq/design/QloqTokens.kt`):

- **Standard Dark vs. AMOLED Dark Toggle (`background == surface`)**: Always keep `ColorScheme.background == ColorScheme.surface` and never flatten overlapping surfaces to a single luminance.
  - **Standard Dark (`amoledDarkMode == false`, default)**: Calm charcoal canvas matched 1:1 by the dark splash screen (`values-night*` `#0E0E10`).
    - **Layer 0 (`canvas` / `background` / `surface`)**: `#0E0E10` — main chat canvas and scaffold background.
    - **Layer 1 (`surfaceLayer1` / `surfaceContainerLow`)**: `#151518` — push drawer and bottom sheets.
    - **Layer 2 (`surfaceLayer2` / `surfaceContainer`)**: `#1F1F23` — primary settings cards (`CardGroup`), composer container, interactive pills, search bar, and drawer rows.
    - **Layer 3 (`surfaceLayer3` / `surfaceContainerHigh`)**: `#29292E` — raised/emphasized tonal controls, composer focused state, bubbles, and top bar capsule.
    - **Highest (`surfaceContainerHighest`)**: `#303036` — M3 Switch unchecked track.
  - **AMOLED Dark (`amoledDarkMode == true`)**: True-black OLED mode (`#000000` canvas, `#121214` Layer 1, `#1E1E21` Layer 2, `#28282C` Layer 3, `#2E2E33` `surfaceContainerHighest`), keeping `outline = #888892` intact.
- **Light Mode Tonal Steps**: Soft neutral surfaces (`#FFFFFF` canvas & `surface`, matched 1:1 by light splash screen `#FFFFFF`; `#F5F5F7` Layer 1, `#EBEBF0` Layer 2, `#E0E0E6` Layer 3, `#D8D8E0` `surfaceContainerHighest`) with `#111114` primary text, `#5C5C66` secondary text, `#8E8E98` muted text, and `#71717A` `outline`. Avoid pastel Material containers.
- **Structural Chrome vs. Interactive Form Controls**:
  - **Structural chrome** (push drawer, bottom dock, settings cards, composer, pills, icon circles): borderless tonal elevation (`0 dp`). **NEVER** add `1.dp` resting hairline borders on structural chrome; separate structure strictly through stepped tonal luminance and spacing.
  - **Interactive form controls** (`Switch`, `Checkbox`, `RadioButton`, `Slider`, `OutlinedTextField`): accessible boundaries via `ColorScheme.outline` (`≥ 3:1` WCAG 1.4.11 contrast against `surfaceContainerHighest` — `#888892` dark, `#71717A` light). **NEVER** collapse `outline` into surface gray.
- **No Full-Width White Banners**: **NEVER** use full-width solid white (`#FFFFFF`) CTA buttons or banners on dark screens. High-contrast off-white (`#ECECEC`) is reserved strictly for compact primary icon circles (e.g., the 38–40 dp Send/Stop button).
- **Typography**: Serif branding (`InstrumentSerifFontFamily` via `QloqWordmarkStyle`) for the `Qloq` wordmark only; sans-serif body (`GeistSansFontFamily`) for all UI chrome, headings, and chat content. Use soft off-white ink in dark mode to avoid OLED halation: primary `#ECECEC`, secondary `#9A9AA3`, muted/placeholders `#6B6B73`.
- **Layout patterns**: Use segmented borderless groups via `CardGroup` (`app/src/main/java/io/github/esnihil/qloq/ui/components/ui/CardGroup.kt`) instead of legacy cards with dividers. Favor generous corner radii, filled/tonal neutral containers, and whole-row click targets.

## Distribution Flavors & Isolation

The `:app` module defines a `distribution` flavor dimension with two flavors sharing the same `applicationId` (`io.github.esnihil.qloq`):

- **`github`** (default): Builds GitHub Release and nightly APKs (`BuildConfig.IS_PLAY_STORE = false`). Owns accessibility-based phone automation components: `PhoneUseAccessibilityService` and `GestureIndicator` under `app/src/github/`.
- **`play`**: Builds the Google Play AAB (`BuildConfig.IS_PLAY_STORE = true`). Excludes `PhoneUseAccessibilityService`, `GestureIndicator`, and in-app self-update checks/prompts.

Gate distribution-specific behavior strictly with `BuildConfig.IS_PLAY_STORE` and flavor source sets so `play` builds never include `github`-only accessibility services or manifests.

## AGPL-3.0 Hygiene Rules

- Preserve `LICENSE` and `NOTICE` at the repository root at all times.
- Retain existing upstream copyright headers and RikkaHub attribution notices when modifying derivative files.
- Keep the in-app **Open-source licenses** screen (`io.github.esnihil.qloq.qloq.about.OpenSourceLicensesPage`) accurate whenever adding or updating major third-party dependencies or attribution notices.
- Do not strip license metadata from third-party modules or forked libraries.

## Build, Test, and Verification Commands

```bash
./gradlew assembleGithubDebug    # Build the GitHub flavor Debug APK (primary local check)
./gradlew assembleGithubRelease  # Build GitHub Release / nightly APKs (arm64-v8a + universal)
./gradlew bundlePlayRelease      # Build the Google Play AAB
./gradlew :ai:test               # Run JVM unit tests for the :ai module
./gradlew test                   # Run JVM unit tests across all modules
./gradlew lint                   # Run Android Lint
./gradlew spotlessApply          # Format Kotlin files changed vs origin/master with ktlint
./gradlew spotlessCheck          # Verify formatting without modifying files
```

Minimum verification before completing changes:
1. Run `./gradlew assembleGithubDebug` for app/UI/resource changes.
2. Run `./gradlew :ai:test` whenever modifying `:ai` protocol, provider, or agent code.

## Core Concepts

- **Assistant**: An assistant configuration with system prompts, model parameters, and conversation isolation (temperature, context size, custom headers, tools, memory options, regex transformations, and prompt injections/lorebooks). (`app/src/main/java/io/github/esnihil/qloq/data/model/Assistant.kt`)
- **Conversation**: A persistent conversation thread holding a tree of `MessageNode`s for branching, metadata, pin status, chat suggestions, optional conversation-level system prompt, and a `ConversationConfig` snapshot (model, reasoning level, search, MCP servers, workspace, skills). Read effective settings via `Settings.getAssistantOf(conversation)` / `Settings.getChatModelOf(conversation)`. Once loaded, the in-memory `ConversationSession` is the single source of truth — mutate and delete conversations only through `ChatService` (`session.update { latest -> ... }` followed by `flush()`). (`Conversation.kt`, `ConversationConfig.kt`, `ConversationSession.kt`)
- **UIMessage**: Platform-agnostic message abstraction encapsulating content parts (text, images, documents, reasoning, tool calls/results), role, timestamp, model ID, token usage, and streaming chunk merging. (`ai/src/main/java/io/github/esnihil/qloq/ai/ui/Message.kt`)
- **MessageNode**: Container holding alternative `UIMessage` branches and `selectIndex` to support regeneration and branch switching. (`app/src/main/java/io/github/esnihil/qloq/data/model/Conversation.kt`)
- **Message Transformer**: Pipeline for transforming messages before provider calls (`InputMessageTransformer`) or after responses (`OutputMessageTransformer`, supporting `visualTransform()` during streaming and `onGenerationFinish()` after completion). Examples include `TemplateTransformer`, `ThinkTagTransformer`, `RegexOutputTransformer`, `DocumentAsPromptTransformer`, `Base64ImageToLocalFileTransformer`, and `OcrTransformer`. (`app/src/main/java/io/github/esnihil/qloq/data/ai/transformers/Transformer.kt`)

## Internationalization

- String resources live in `app/src/main/res/values*/strings.xml`; feature modules such as `:search` maintain their own `values*/strings.xml`.
- Reference strings with `stringResource(R.string.key_name)` in Compose and use a page prefix (e.g., `setting_page_`, `about_page_`, `open_source_licenses_`).
- When localization is not requested, add clean English entries to `app/src/main/res/values/strings.xml` as fallback strings.
- Use the `tools/i18n` CLI (Bun) to add, translate, or clean up strings across locales (see `.agents/skills/i18n-localization/SKILL.md`).

## Agent Skills

- `.agents/skills/publish-release/SKILL.md`: Release tagging and GitHub Releases workflow for `esnihil/qloq`.
- `.agents/skills/find-hugeicons/SKILL.md`: Searching available HugeIcons names before using them in Compose.
- `.agents/skills/i18n-localization/SKILL.md`: Managing multi-locale Android string resources.
- `.agents/skills/jetpack-compose-performance/SKILL.md`: Diagnosing and optimizing Jetpack Compose performance.
