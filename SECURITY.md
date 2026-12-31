# Security Policy

## Supported Versions

Security fixes are provided for the latest release line:

| Version | Supported |
| :--- | :--- |
| `v1.1.x` | Yes |
| Older / unreleased snapshots | No |

## Reporting a Vulnerability

Please **do not** report security vulnerabilities in public GitHub issues.

Submit a private report via GitHub Security Advisories:

- https://github.com/esnihil/qloq/security/advisories/new

Include as much detail as possible to help reproduce and assess the issue:

- Affected version (e.g., `v1.1.0`), build flavor (`github` or `play`), and Android version
- Steps to reproduce or proof-of-concept
- Potential impact and any suggested mitigation

## Scope

Security reports are especially welcome for:

- **BYOK API key & credential handling** (storage, logging, backup/export, OAuth callbacks)
- **Embedded local Ktor Web UI server** (authentication, binding, local network exposure)
- **Workspace & Phone Use permissions** (PRoot sandbox boundaries, SSH handling, `MANAGE_EXTERNAL_STORAGE`, `PhoneUseAccessibilityService`)
- **MCP / tool execution** (command injection, unintended network or file access)

Third-party vulnerabilities in upstream libraries or user-configured AI/MCP servers should also be reported to their respective maintainers.

## Network Security Design Note

Qloq's `network_security_config.xml` intentionally permits cleartext HTTP and trusts user-installed CA certificates in addition to system CAs. This is required to support local/LAN LLM servers (such as Ollama, LM Studio, and vLLM), self-hosted WebDAV/MCP endpoints, private CA-signed services, and local proxies. It is never used for remote telemetry; all remote connections go exclusively to user-configured endpoints.

## Response Timeline

We aim to acknowledge new private advisories and share an initial assessment **within 7 days**. Coordinated disclosure timing will be agreed upon once a fix is ready.
