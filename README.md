# Qloq

A minimal, edge-to-edge monochrome Android AI and MCP client built with Jetpack Compose.

[![Releases](https://img.shields.io/github/v/release/esnihil/qloq?style=flat-square&label=Release&color=1F1F23&labelColor=0E0E10)](https://github.com/esnihil/qloq/releases)
[![License: AGPL-3.0](https://img.shields.io/badge/License-AGPL--3.0-1F1F23?style=flat-square&labelColor=0E0E10)](LICENSE)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-1F1F23?style=flat-square&labelColor=0E0E10)](#download--install)

[Download](#download--install) · [What's Different](#upstream-attribution--whats-different-in-qloq) · [Privacy & Permissions](#privacy--permissions) · [Building](#building) · [Security](SECURITY.md)

---

## Download & Install

Download the latest signed APK directly from [GitHub Releases](https://github.com/esnihil/qloq/releases).

- **Requirements:** Android 8.0+ (`minSdk 26`).
- **Which APK should I choose?**
  - **`arm64-v8a` (recommended):** Smaller download suited for most modern Android phones and tablets.
  - **`universal`:** Larger APK containing all supported ABIs (`arm64-v8a`, `x86_64`) if you are unsure of your device architecture or running an emulator.
- **Verification & sideloading:** GitHub displays SHA-256 checksums for each release asset so you can verify downloads before installing. Because Qloq is distributed directly from GitHub as a FOSS APK, you will need to allow **Install unknown apps** for your browser or file manager, and Google Play Protect may show a standard sideload warning prompt.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/01-home.jpg" width="260" alt="Qloq Home screen" /><br /><sub><b>Home</b></sub></td>
    <td align="center"><img src="docs/screenshots/02-charts.jpg" width="260" alt="Inline Charts" /><br /><sub><b>Inline Charts</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/03-tools-modes.jpg" width="260" alt="Tools and Modes" /><br /><sub><b>Tools &amp; Modes</b></sub></td>
    <td align="center"><img src="docs/screenshots/04-sidebar.jpg" width="260" alt="Push Sidebar" /><br /><sub><b>Push Sidebar</b></sub></td>
  </tr>
</table>

*Light-mode screenshots are shown above for crispness on dark backgrounds. Qloq includes **Light**, **Standard Dark (`#0E0E10`)**, and **Pure AMOLED Black (`#000000`)** themes.*

## Upstream Attribution & What's Different in Qloq

Qloq is an independently maintained **AGPL-3.0** snapshot derivative based on [RikkaHub](https://github.com/rikkahub/rikkahub) baseline tag **`v3.4.1`** (commit `52656fa1ff48e21381214b8e43e760e5a53d446d`), Copyright (C) re-ovo and contributors. Modified by **esnihil** in **2026** for [Qloq](https://github.com/esnihil/qloq). See [NOTICE](NOTICE) and [LICENSE](LICENSE) for full attribution and license terms.

Key changes specific to Qloq in this repository:

- **Monochrome `QloqTokens` design system:** Light, Standard Dark (`#0E0E10`), and Pure AMOLED Black (`#000000`) themes with borderless tonal depth and matched splash screens.
- **Custom typography:** Pairs **Instrument Serif** (wordmark and editorial headings), **Geist Sans** (UI and chat), and **JetBrains Mono** (code blocks).
- **Guided 3-step onboarding flow:** Walks through provider setup, on-device tools, and choosing between Minimalist or Action Cards home layouts.
- **Discovery & navigation UX:** Home capability action cards, a Tools quick sheet, and pull-down-to-search.
- **Hybrid Smart Dictation:** Supports direct audio input on compatible models, live monochrome waveform, optional LLM dictation polish with one-tap undo, Android `SpeechRecognizer` and multi-provider ASR support, plus optional auto-read replies.
- **Matte fade-out edges & Material 3 Expressive polish:** Replaces real-time blur with borderless matte edge fades for smooth scrolling, paired with Material 3 Expressive loading indicators (`ContainedLoadingIndicator`, `LinearWavyProgressIndicator`), `MaterialShapes` morphing badges, hollow progressive reasoning-depth icons, full-color AI brand logos, expressive spring motion, native overscroll stretch, and tactile haptics.
- **Exact IME bottom-lock scrolling & clean startup:** Synchronous zero-drift keyboard bottom lock when at the end of a chat (without disturbing mid-chat reading), full-row collapsible matte translation cards, and a settings-gated splash screen that prevents route flicker on launch.
- **Open-Source Licenses & Credits screen:** Dedicated in-app screen listing upstream RikkaHub attribution and third-party notices.
- **No remote APK self-update checks:** `UpdateChecker` is stubbed out so the app never phones home to prompt for external APKs.
- **Independent identity:** Separate application ID (`io.github.esnihil.qloq`), storage identifiers, and MCP OAuth client metadata (`docs/oauth/client.json`).

## Core Capabilities

- **Multi-Provider LLM Chat:** Connect OpenAI, Anthropic, Google Gemini, and custom OpenAI-compatible endpoints with per-assistant prompts, model overrides, custom headers/bodies, and conversation branching.
- **Reasoning & Tool Execution:** Streamed thinking blocks, structured tool-call cards, web search integrations, and interactive tool approvals.
- **Rich Output & Previews:** Markdown rendering with syntax highlighting, LaTeX math, Mermaid diagrams, tables, and live HTML previews.
- **Linux & SSH Workspaces:** Sandboxed local PRoot Linux workspaces and remote SSH sessions with an integrated terminal emulator and file tools.
- **Media Creation:** Dedicated image and video generation sessions with provider/model selection and gallery management.
- **AI Translator:** Built-in translation workspace with customizable prompts and models.
- **MCP & Skills:** Model Context Protocol (MCP) server support (including OAuth) and modular agent skill packages.
- **Built-in Web UI:** Embedded Ktor web server for accessing chats and settings from desktop browsers on the local network.
- **Cloud & Local Backup:** Export, import, and sync conversations, assistants, and provider configurations locally or via WebDAV.

## Tech Stack

- **Language & Concurrency:** Kotlin, Coroutines & Flow
- **UI & Navigation:** Jetpack Compose, Material 3 Expressive (`graphics-shapes`), Navigation 3, Coil
- **Architecture & DI:** Koin, Room, DataStore Preferences, Paging 3
- **Networking & Serialization:** OkHttp, Ktor, Retrofit, `kotlinx.serialization`
- **Rich Rendering & Tooling:** BetterText (Markdown / JLatexMath / Highlight), Termux `terminal-emulator` core, QuickJS

## Privacy & Permissions

Qloq is **BYOK (Bring Your Own Key)** and **local-first**:

- Requests go directly from your device to the AI, search, WebDAV, SSH, or MCP endpoints you configure.
- **Automatic model-catalog refresh:** Qloq periodically refreshes its local model metadata catalog from `https://models.dev/api.json` (every 4 hours, via `ModelsDevUpdater.kt` with `ETag` caching) to keep model capabilities and pricing up to date. No prompts, API keys, or user identifiers are sent with this request.
- **Zero analytics or telemetry trackers** and no third-party tracking SDKs.
- **No remote self-update checks** or background prompts for external APKs.
- **Optional embedded Web UI:** Disabled by default. When enabled, it binds to localhost only (`127.0.0.1`) by default; enable JWT authentication with a strong password before exposing it to your local network (LAN).
- Conversations, assistants, and settings are stored locally on your device, and local DataStore credentials, the Room database (`qloq_db`), and shared preferences are excluded from Android cloud backup and device-to-device transfer.
- **Network security config (`network_security_config.xml`):** Cleartext HTTP traffic and user-installed CA certificates are permitted so users can connect to local/LAN LLM servers (such as Ollama, LM Studio, or vLLM), self-hosted WebDAV/MCP endpoints, private CA-signed services, and local proxies. This configuration is never used for remote telemetry.

All sensitive permissions are **strictly opt-in** and tied to local features you explicitly enable:

| Permission | Scope | Purpose (Opt-In / Local Only) |
| :--- | :--- | :--- |
| `BIND_ACCESSIBILITY_SERVICE` (Phone Use) | GitHub flavor only | Optional UI automation service when Phone Use is enabled by the user (Android 11+). |
| `MANAGE_EXTERNAL_STORAGE` | GitHub flavor only | Optional shared-storage mount for local Linux workspaces. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | GitHub flavor only | Optional prompt to keep long-running background sessions alive. |
| `PACKAGE_USAGE_STATS` | Core (optional) | Powers the optional on-device Screen Time tool. |
| `READ_CALENDAR` / `WRITE_CALENDAR` | Core (optional) | Powers the optional on-device Calendar tool. |
| `CAMERA` | Core (optional) | Optional QR code scanner and camera shortcut. |
| `RECORD_AUDIO` | Core (optional) | Optional voice input / speech recognition. |
| `POST_NOTIFICATIONS` / `FOREGROUND_SERVICE*` | Core | Keeps user-initiated tasks alive (active streaming, media generation, sandboxed shell, local web server, local OAuth callback). |
| `ACCESS_LOCAL_NETWORK` / `ACCESS_WIFI_STATE` / `CHANGE_WIFI_MULTICAST_STATE` | Core (optional) | Optional embedded Ktor Web UI and `.local` mDNS discovery on your local network. |
| `INTERNET` | Core | Connects directly to user-configured LLM, MCP, search, and sync endpoints. |

## Building

Clone the repository, install web UI dependencies, and build the GitHub Debug APK with Gradle:

```bash
cd web-ui && pnpm install --frozen-lockfile && cd ..
./gradlew :app:assembleGithubDebug --console=plain
```

Verification commands matching CI:

```bash
./gradlew spotlessCheck --console=plain
./gradlew :ai:test :speech:test :mediagen:test :search:test :document:test :oauth:test :ui:test :common:test :app:testGithubDebugUnitTest --console=plain
./gradlew :app:assembleGithubDebug --console=plain
```

Requirements:
- Android Studio (recent stable)
- **JDK 21** (CI uses JetBrains Runtime 21; Gradle daemon toolchain is configured for JDK 25 via `gradle/gradle-daemon-jvm.properties`)
- **Node 22** and **pnpm 11** (required for `:web:buildWebUi`)
- Android SDK (`compileSdk 37` minor API level 2, `minSdk 26`)

See [CONTRIBUTING.md](CONTRIBUTING.md) for issue templates, verification steps, and contribution guidelines.

## License

Qloq is free and open-source software licensed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**. See [LICENSE](LICENSE) and [NOTICE](NOTICE) for details.
