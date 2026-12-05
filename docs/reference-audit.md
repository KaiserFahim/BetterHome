# Reference audit

Audit date: 2026-10-04. Classification labels follow the recreation brief.

## Supplied artifacts

| Artifact | SHA-256 | Status |
| --- | --- | --- |
| `BetterHome-1.0-BETA.jar` | `CBBDC161341F5ADE74B54D81742A0CCD8661DC79F5E198513612EDDD31A06F0F` | Preserved, inspected |
| `BetterHome-1.0-BETA/` | extracted archive tree | Preserved, inspected |

The archive contains nine top-level implementation classes (plus one anonymous inner task), `plugin.yml`, `config.yml`, Maven metadata and no Java source. CFR 0.152 and `javap`-compatible bytecode inspection were used from a temporary tools directory; no decompiled source is shipped as recreation source.

## Confirmed original behavior

| Fact | Evidence | Classification |
| --- | --- | --- |
| Main class `de.xdanarts.betterhome.BetterHome`, version `1.0-BETA`, API `1.21` | bundled `plugin.yml` | JAR CONFIRMED |
| Commands `/home` (`homes`), `/sethome`, `/delhome` | bundled `plugin.yml`; command bytecode | JAR CONFIRMED |
| Legacy nodes `betterhome.home`, `.sethome`, `.delhome`, `.homes.1/2/3/5/10/16/unlimited`, `.admin` | bundled `plugin.yml`; `HomeManager#getMaxHomes` | JAR CONFIRMED |
| UUID files at `plugins/BetterHome/homes/<uuid>.yml` | `HomeManager` bytecode | JAR CONFIRMED |
| Keys `homes.<display-name>.world/x/y/z/yaw/pitch`; insertion ordering retained | `HomeManager#loadPlayer/savePlayer` | JAR CONFIRMED |
| Case-insensitive home lookup, original display case retained | `HomeManager`; command bytecode | JAR CONFIRMED |
| Names sanitized to ASCII letters, digits, `_`, `-`, maximum 24 | `SetHomeCommand` and `PlayerListener` | JAR CONFIRMED |
| GUI name capture stores the player's submission-time location | `PlayerListener#onChat` | JAR CONFIRMED |
| A new warmup cancels/replaces an existing one | `TeleportHelper#teleport` | JAR CONFIRMED |
| Movement threshold is squared distance `> 0.09` (0.3 blocks); yaw/pitch alone do not cancel | `TeleportHelper` | JAR CONFIRMED |
| Cooldown is recorded after the teleport call; defaults warmup 3s/cooldown 5s | `TeleportHelper`; bundled config | JAR CONFIRMED |
| Small menus use 36 slots for entitlement ≤6; large menus use 54 and 12 homes/page | `HomeGUI` | JAR CONFIRMED |
| Bed and dye arrays, separator arrays and 16-color sequence | `HomeGUI`; bundled config | JAR CONFIRMED |
| Delete confirmation is 27 slots; cancel 10/11, info 13, confirm 15/16 | `ConfirmDeleteGUI` | JAR CONFIRMED |

## Conflicts and decisions

- The supplied beta only includes pre-purchase/pre-edit code. Purchase and edit visual details therefore come from public prose and reuse the beta's visual vocabulary; their exact later-version pixels cannot be certified. **PUBLICLY DOCUMENTED + IMPLEMENTATION DECISION**.
- The beta silently strips invalid characters. The later public update says chat validation was fixed. This recreation rejects invalid input instead of silently mutating it. **PUBLICLY DOCUMENTED**.
- The beta stores only world names. This recreation reads that format and adds world UUID, stable home UUID, revision and original redundant name fields on save. **IMPLEMENTATION DECISION for race safety and compatibility**.
- The owner requested Paper/Minecraft 26.2. Paper's current stable service reported build 129; official documentation requires Java 25 and permits `api-version: '26.2'`. **OWNER REQUESTED**.
- No original plugin data folder, screenshots, Vault provider fixture, PlaceholderAPI runtime or newer binary was supplied. Those parity paths remain evidence gaps; see `feature-parity.md`.
