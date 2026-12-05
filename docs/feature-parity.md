# Feature parity and validation

| Requirement | Implementation | Evidence / validation |
| --- | --- | --- |
| Original commands, aliases and named completion | `BetterHomeCommands`, `plugin.yml` | JAR audit; compile and unit build |
| Original YAML import and exact coordinate precision | `YamlHomeRepository`, `Home` | JAR audit; legacy fixture runtime-migrated with counts and decimals retained |
| 4/6-row menus, 6/12 visible controls, paging, bed order | `HomeMenu` | Slot arrays copied from audited bytecode; later controls marked inferred |
| Secure holder/action identity and transfer cancellation | `HomeMenu`, `MenuListener` | Code validation; runtime smoke boot |
| Chat naming/cancel/timeout | `ChatSessionManager` | Submission-location behavior from JAR; later validation policy |
| Staged location editing with stale identity/revision guard | `EditDraft`, `EditMenu`, `HomeService#saveEdit` | Public feature; new implementation |
| Case-insensitive mutation blacklist | `WorldRules`, shared service/chat/menu paths | Public v1.0.2 behavior |
| Tier defaults/custom priority/unlimited safety | `TierService`, `EntitlementSnapshot` | Unit regression tests |
| Vault purchase validation, spam guard, durable count, compensation journal | `PurchaseService`, `PurchaseJournal` | Public v1.0.1/v1.0.5; compile-tested, provider integration not available locally |
| Teleport warmup, movement cancellation and cooldown | `TeleportManager`, `TeleportListener` | Defaults/threshold confirmed from JAR; target revalidation added |
| Eleven placeholders | `BetterHomeExpansion` | Public v1.0.4/v1.0.5 list; optional class loading isolated |
| Config upgrade and backup | `ConfigMigrator` | Original bundled beta config runtime-migrated to v2; timestamped 5,290-byte backup verified |
| Paper 26.2 target | Gradle/API/plugin metadata | Compiled and booted against `26.2.build.129-stable` with Temurin 25.0.4.1 |

Detailed commands and outcomes are recorded in `test-results.md` and `migration-report.md`.

## Deliberate safety fixes versus the beta

- Invalid names are rejected rather than silently rewritten.
- Menu actions use holder/session identity and slot-bound actions, not titles or display text.
- Delete/edit/teleport targets use stable UUID and revision checks.
- All inventory clicks in an open plugin view and drags touching the top inventory are cancelled.
- Missing worlds give a direct failure and never redirect to spawn.
- Purchases use one guarded path for command and GUI, invalidate a menu token after its first purchase attempt, and journal non-atomic economy/storage work.
- Unlimited entitlement is a flag and its pagination is demand-driven.

## Evidence gaps / not claimed

- No later v1.0.1–v1.0.5 binary or screenshot was available, so the edit and purchase slot pixels are inferred from public prose and the beta theme.
- No owner production data folder was available; a two-home fixture in the exact recovered beta format migrated successfully, but this is not a production-data count report.
- Vault/economy, PlaceholderAPI, LuckPerms, Geyser/Bedrock, and conflicting-command-owner combinations require deployment fixtures not present in this workspace.
- Folia and proxy-wide/cross-server homes are not implemented or claimed.
