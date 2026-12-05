# Verification results

Date: 2026-10-04

## Build and unit tests

- Toolchain: Temurin 25.0.4.1 LTS
- Gradle wrapper: 9.1.0
- Paper API: `26.2.build.129-stable`
- Command: `gradlew.bat --no-daemon clean test jar --warning-mode all`
- Result: success, no Gradle deprecation warnings
- Tests: 8 executed, 0 failed
- Covered pure-logic cases: finite tier math, retained purchases after downgrade, explicit unlimited behavior, checked overflow, negative legacy counts, authorization/economy purchase gating, valid name normalization and unsafe-name rejection

## Runtime smoke test

- Server: Paper 26.2 build 129 (`9240f58`)
- Java: Temurin 25.0.4.1
- Exact tested plugin SHA-256: `DA849C3E118162211406341B8809159A1BA42454E15D94EDF49AD7DAAD23267E`
- Result: plugin discovered, enabled, reached server ready state, disabled and exited with code 0
- Vault absent: base plugin booted and purchases were safely disabled
- PlaceholderAPI absent: base plugin booted without optional API class-loading failure
- Legacy fixture migration: passed; see `migration-report.md`

## Not runtime-verified here

- A full Vault plugin plus an economy provider and live player debit/refund paths
- The distributable/shaded PlaceholderAPI plugin (the Maven compile artifact is intentionally not a runnable distribution)
- Live inventory interaction screenshots, LuckPerms permission changes, Geyser/Bedrock controls and command-owner conflicts

These gaps are integration-environment limits, not claims of completion. The corresponding code paths compile against the official APIs and fail closed when integrations are absent.
