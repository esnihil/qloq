# Qloq

A minimal, edge-to-edge monochrome Android AI client built with Jetpack Compose.

Repository: [github.com/esnihil/qloq](https://github.com/esnihil/qloq)

---

## Screenshots

| Home | Inline Charts | Tools & Modes | Push Sidebar |
| :---: | :---: | :---: | :---: |
| ![Home](docs/screenshots/01-home.jpg) | ![Inline Charts](docs/screenshots/02-charts.jpg) | ![Tools & Modes](docs/screenshots/03-tools-modes.jpg) | ![Push Sidebar](docs/screenshots/04-sidebar.jpg) |

## Design Philosophy

Qloq pairs a quiet, monochrome-first visual system with full edge-to-edge layouts, tactile container hierarchy, and fluid Navigation 3 transitions—keeping focus on conversations, reasoning traces, code, and tool output without visual clutter.

## Core Capabilities

- **Multi-Provider LLM Chat**: Connect OpenAI, Anthropic, Google Gemini, and custom OpenAI-compatible endpoints with per-assistant prompts, model overrides, custom headers/bodies, and conversation branching.
- **Reasoning & Tool Execution**: Streamed thinking blocks, structured tool-call cards, web search integrations, and interactive tool approvals.
- **Rich Output & Previews**: Markdown rendering with syntax highlighting, LaTeX math, Mermaid diagrams, tables, and live HTML previews.
- **Linux & SSH Workspaces**: Sandboxed local PRoot Linux workspaces and remote SSH sessions with an integrated terminal emulator and file tools.
- **Media Creation**: Dedicated image and video generation sessions with provider/model selection and gallery management.
- **AI Translator**: Built-in translation workspace with customizable prompts and models.
- **MCP & Skills**: Model Context Protocol (MCP) server support (including OAuth) and modular agent skill packages.
- **Built-in Web UI**: Embedded Ktor web server for accessing chats and settings from desktop browsers on the local network.
- **Cloud & Local Backup**: Export, import, and sync conversations, assistants, and provider configurations locally or via WebDAV.

## Tech Stack

- **Language & Concurrency**: Kotlin, Coroutines & Flow
- **UI & Navigation**: Jetpack Compose, Navigation 3, Haze, Coil
- **Architecture & DI**: Koin, Room, DataStore Preferences, Paging 3
- **Networking & Serialization**: OkHttp, Ktor, Retrofit, `kotlinx.serialization`
- **Rich Rendering & Tooling**: BetterText (Markdown / JLatexMath / Highlight), Termux terminal-emulator core, QuickJS

## Building

Clone the repository and build the GitHub Debug APK with Gradle:

```bash
./gradlew :app:assembleGithubDebug
```

Other common commands:

```bash
./gradlew test          # Run JVM unit tests across modules
./gradlew lint          # Run Android Lint
./gradlew spotlessCheck # Check Kotlin formatting
```

Requirements:
- Android Studio (recent stable) with JDK 17+
- Android SDK (compileSdk 37, minSdk 26)

## License

Qloq is free and open-source software licensed under the GNU Affero General Public License v3.0 (AGPL-3.0). See [LICENSE](LICENSE) and [NOTICE](NOTICE) for details.
