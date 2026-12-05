# BMS BetterHome recreation — complete Codex implementation prompt

## 0. Editable project settings and references

```yaml
project:
  display-name: BetterHome
  implementation-label: BMS maintained recreation
  package-prefix: com.bms.betterhome
  release-version: 1.0.0-bms
  backend-target: Paper survival server
  server-version-requested-by-owner: "26.2"
  exact-paper-build: DISCOVER_FROM_PROVIDED_SERVER
  java-version: DISCOVER_FROM_TARGET_PAPER_REQUIREMENTS
  original-jar: reference/BetterHome-1.0-BETA.jar
  original-jar-extracted: reference/BetterHome-1.0-BETA
  extracted-reference: reference/extracted/
  original-data-folder: reference/BetterHome-data/
  optional-screenshots: reference/screenshots/
  preserve-command-names: true
  preserve-permission-prefix: betterhome
  preserve-placeholder-prefix: betterhome
  preserve-original-gui: true
```

Paths above are suggested input locations, not a claim that these files already exist. Discover the actual filenames supplied in the workspace. Keep links and settings here easy to change.

Public sources checked on 4 October 2026:

| ID | Source | URL |
| --- | --- | --- |
| S0 | Current overview | https://www.spigotmc.org/resources/betterhome-donutsmp-style-gui-home-system-beta.136808/ |
| S1 | Complete update index | https://www.spigotmc.org/resources/betterhome-donutsmp-style-gui-home-system-beta.136808/updates |
| S2 | First update, conflicting version labels | https://www.spigotmc.org/resources/betterhome-donutsmp-style-gui-home-system-beta.136808/update?update=648139 |
| S3 | v1.0.2 | https://www.spigotmc.org/resources/betterhome-donutsmp-style-gui-home-system-beta.136808/update?update=648234 |
| S4 | v1.0.3 | https://www.spigotmc.org/resources/betterhome-donutsmp-style-gui-home-system-beta.136808/update?update=648237 |
| S5 | v1.0.4 | https://www.spigotmc.org/resources/betterhome-donutsmp-style-gui-home-system-beta.136808/update?resource_update_id=648239 |
| S6 | v1.0.5 | https://www.spigotmc.org/resources/betterhome-donutsmp-style-gui-home-system-beta.136808/update?resource_update_id=648307 |

For implementation dependencies, consult the current official Paper documentation, VaultAPI repository/documentation, PlaceholderAPI developer documentation and Adventure MiniMessage documentation. Resolve actual artifacts and versions; do not invent Maven coordinates for the owner's server version.

## 1. Your assignment

Build the complete working plugin, source project and installable JAR. Reproduce the supplied original BetterHome version's GUI and observable behavior, then incorporate every published addition and fix through v1.0.5. Do not deliver only a plan, a scaffold, a renamed original JAR or a simplified generic homes plugin.

The owner reports that the developer stopped development and no longer has the newer files. The owner can supply the original version 1 JAR and/or extracted files. That report is project context, not independently verified public evidence.

The public listing has five update posts. The newest verified feature post is v1.0.5. No v1.0.6 post was found during preparation. The first post says v1.1.0 in its heading but v1.0.1 in its body. Treat it as the buy/edit feature update; do not infer an additional release from this mismatch. If the owner supplies separate v1.0.6 notes, add them to the evidence matrix explicitly.

Exactness means original visual fidelity plus all documented later features. It does not mean reproducing bugs. Unavailable later binaries mean exact later-version pixel and behavioral parity cannot be certified from prose alone. Identify inferred details honestly and use the original JAR wherever the description does not settle them.

## 2. Inspect the reference before coding the menus

1. Read workspace instructions and discover supplied reference files. Preserve originals and record SHA-256 hashes. Work on copies.
2. Inventory archive contents, plugin.yml, bundled YAML, messages, metadata, classes and resources. Extraction gives resources and compiled classes, not necessarily Java source.
3. Inspect/decompile the supplied JAR as needed to understand behavior and configuration. Write maintainable implementation code; preserve applicable notices for any material reused. Identify the recreation separately from the original author.
4. Recover inventory size, zero-based slot positions, title formatting, materials, colored-bed sequence, fillers, borders, separators, header, navigation, item names/lore, sounds and click handlers. Check classes as well as YAML: menus may be constructed programmatically.
5. Inspect command aliases, tab completion, permission nodes, default home naming, overwrite behavior, home ordering, data layout, precision and event handling.
6. Run the original only on an isolated disposable test server if execution is available. Capture menus for small limits, filled/empty slots, multiple pages, deletion, editing and purchases when those features exist in that JAR. Compare identical fixtures against the recreation.
7. Produce docs/reference-audit.md and docs/gui-slot-map.md. Include each recovered fact's file/class or runtime evidence. Classify requirements as PUBLICLY DOCUMENTED, JAR CONFIRMED, OWNER REQUESTED or IMPLEMENTATION DECISION. Track conflicts and unresolved details.

If no JAR has been provided, continue independent build and documented-feature work. Mark exact original slot maps, text and storage compatibility as blocked pending the reference. Never claim you inspected an absent JAR or achieved exact parity without evidence.

## 3. Published feature ledger

The following is a compact paraphrase of the checked sources. Later sections specify implementation and validation decisions rather than claiming extra original features.

### S0 — overview behavior

Beds and dyes form paired home controls in two three-column groups. Occupied beds teleport; red dye starts deletion. Empty slots use white beds/dye and chat naming with cancel and menu return. Small menus have four rows; large menus have six, twelve homes per page and navigation. Deletion uses a three-row confirm/cancel inventory. Editing offers current-location capture, coordinates/rotation, save and cancel. Buying uses diamond-block/cyan-dye controls. A header explains entitlement. Teleports have configurable title countdown, movement cancellation and cooldown. Materials, sixteen bed colors, borders, text/lore, MiniMessage, timings, integrations and blacklist are configurable. Commands: home/homes, home name, sethome optional-name, delhome name, buyhomeslot/buyslot. Completion offers home names. Command permissions use betterhome.command.home/sethome/delhome/buyhomeslot; buying also uses betterhome.buyhome. betterhome.* grants access; betterhome.admin defaults to op with unlimited entitlement. Tier nodes use betterhome.tier.default/vip/premium/elite/unlimited. Paper and optional Vault/economy and PlaceholderAPI are listed. Purchases persist. The overview lists 1.21, 26.1 and 26.2 as tested, while its requirement text narrows to 1.21–1.21.4; verify the owner's actual runtime.

### S2 — first feature update

Adds Vault-funded slot purchases and editing from Shift+Click. Its text targets Paper 1.21.4+. The title/body version mismatch is documented above.

### S3 — v1.0.2

Adds settings.world-blacklist with case-insensitive names, guarding command creation, GUI creation and location edits. Fixes edit-position updates and chat-name validation, improves economy handling and permission coverage, and supplies blocked-world feedback. Lists Paper 1.21.1+ and optional Vault.

### S4 — v1.0.3

Fixes edit-menu null crashes and updates when a home disappears. Replaces exception-driven optional lookup with safe branching, prevents update races and provides failure fallbacks.

### S5 — v1.0.4

Adds optional statistics placeholders: homes, max_homes, available, has_homes and home_limit_reached under betterhome. Reiterates edit-null and stale-home fixes; improves listener checks, startup handling and registration error containment. Removes deprecated calls and reduces repeated placeholder lookups. Claims data compatibility and Paper 1.21.0–26.2.X.

### S6 — v1.0.5

Adds configurable tiers (free/buyable/price): default 1/2/1000, vip 3/4/800, premium 5/5/500, elite 10/6/250, unlimited unrestricted/free. Custom tiers supported. Header/buy controls expose entitlement and tier pricing. New betterhome placeholders: tier, free_slots, purchased_slots, can_buy_more, remaining_buyable, slot_cost. Fixes unlimited overflow, repeat purchases, empty-tier-name indexing, permission inconsistency, negative purchased counts and missing config upgrades. Adds permission-tiers during migration, preserves homes/purchases, ranks unlimited above elite/premium/vip/default, caches tier detection, sanitizes names and strengthens config/economy/null handling. Purchase validation and withdrawal-to-entitlement flow are serialized. The post claims seven new placeholders but enumerates six; implement the six listed, yielding eleven total with S5. Do not fabricate the seventh.

## 4. Required command and permission contract

Implement every command in the ledger, with aliases, player/console handling, usage feedback and permission-aware completion. Retain exact names and defaults after confirming plugin.yml. Inventory actions must call the same services as commands, so permission, entitlement and world rules cannot diverge.

For purchases require both the buy command permission where applicable and betterhome.buyhome. GUI purchasing requires purchase authorization too. Editing a location requires sethome authorization. Deleting via GUI requires delhome authorization. Showing a GUI must not grant mutation access. Tab completion must never reveal another player's homes.

Retain any legacy permission nodes discovered in the original as explicitly documented compatibility aliases. Do not silently drop them. Verify wildcard/admin behavior in Bukkit and LuckPerms, including explicit false nodes. Treat admin's documented unlimited access as an explicit entitlement override; do not invent undocumented cooldown or blacklist bypasses.

Avoid conflict with another homes plugin: document removal/disablement of the original and competing command owners, plus namespaced command behavior. Install on the Paper survival backend; no Velocity proxy plugin is required for this scope. Cross-server homes, shared proxy state and Folia support are separate features and must not be claimed without implementation/testing.

## 5. Home operations and input

Use UUID ownership and persistent world UUID plus name and x/y/z/yaw/pitch. Preserve double coordinate and float rotation precision. Reproduce original naming, casing, home sorting, overwrite rules and default name from the reference.

Route GUI and command operations through a shared HomeService. Replacing an existing home must not consume an extra slot; new creation must respect current entitlement. After any async work, revalidate owner, target identity, existence, permission, world and capacity immediately before mutation. Use stable IDs or revision numbers so deleting/recreating a name cannot cause a stale edit session to modify the replacement.

Suggested fallback ONLY when the JAR does not settle naming: 1–32 ASCII letters/digits/underscore/hyphen, case-insensitive unique keys and original display case. Reject control characters, separators and traversal-like names. Never concatenate names into file paths, SQL or executable expressions. Do not interpret player names/home names as MiniMessage markup: insert them as literal components.

GUI chat creation needs one bounded session per player. Consume naming chat privately, support case-insensitive cancel, and return to the appropriate menu page. Schedule Bukkit mutations on the server thread; chat events may be asynchronous. Resolve from the JAR whether creation captures the click location or submission location, then document it and blacklist-check the actual stored target. Revalidate after permission/tier changes. Invalid names must have clear feedback and must never create partial data. Clean up sessions on timeout, quit, shutdown and replacement by another session.

Treat invalid/missing worlds and malformed locations as unavailable homes with useful feedback; do not silently teleport to spawn. Blacklist creation and edits against destination world names case-insensitively. Do not invent a teleport blacklist or whitelist feature absent reference evidence. Check blacklist on current-location capture and again on final save; manual coordinates cannot bypass it.

## 6. GUI fidelity and event safety

Copy the original slot map and presentation before adding later controls. Use actual inventory holder/session identity and action metadata; do not identify menus only by their title or buttons only by item display names. Keep user-facing text free of internal implementation details.

Build a render model mapping each visible slot to its exact action and stable home identity. Handle four-row and six-row layouts, paired controls, header, tier breakdown, locked/purchasable states and paging. Reserve space for later purchase/navigation items without overriding home cells. Recover small-layout capacity and the switch threshold from the JAR. Do not guess that twelve homes fit in the four-row layout.

For later-version details unavailable in the original, use the existing style, make defaults configurable and mark the slot/text choices as inferred. Do not redesign the GUI into a different theme.

Editing must stage a draft: no disk or live-home changes before Save. Support the reference's actual coordinate and rotation interaction, and the documented current-location shortcut. Validate finite values, world/bounds and home revision. Save once and persist; Cancel or closing without saving discards. Do not add renaming merely because the menu is called Edit unless the JAR shows it.

Delete confirmation must refer to the selected home identity and revalidate it at confirmation. Cancel leaves data untouched. Follow the original command's direct-delete semantics unless reference evidence shows command confirmation too.

Cancel dangerous inventory transfer paths while the plugin menu is open: shift transfers, number-key swaps, offhand swaps, double-click collecting, dragging across top slots, drop and creative actions. GUI items must never enter player inventory or be replaced by player items. Navigation and repeat clicks must not duplicate actions. Clamp pages after deletions/entitlement changes. An unlimited player should receive bounded, demand-driven pages with an available creation cell, never billions of empty items/pages.

## 7. Entitlement and tier resolution

Ship the verified default tiers. Do not replace them with BMS donor ranks without owner-selected limits and prices. Supply an example of mapping any LuckPerms group to these permission nodes; group names themselves must not determine entitlement.

Use explicit priority for custom tiers. Built-in order follows S6; ties must resolve deterministically. Use default when no tier matches, and report unusable tier configuration clearly. Handle empty IDs, missing display names, invalid prices, negative counts and numeric overflow. Cache carefully: check effective permissions again at purchase/save and refresh GUI/placeholders after relevant changes; never require relogging for a LuckPerms change to become effective.

The following is a proposed recreation policy for behavior the public prose does not fully specify; compare against the supplied reference and record any evidence-based change:

```
P = durable nonnegative lifetime purchased-slot count
F = selected tier free slots
B = selected tier maximum buyable slots
L = F + P for a finite tier, with checked arithmetic
remaining_buyable = max(0, B - P)
available = max(0, L - home_count)
limit_reached = home_count >= L
can_buy_more = finite tier AND remaining_buyable > 0
               AND authorized purchase AND usable economy
```

Deleting homes does not erase purchased slots or refund money. Tier upgrades/downgrades do not erase homes or purchases. If a downgrade makes P exceed B, retain those permanent purchases and prevent further buying. If total homes exceed L because free allowance fell, preserve all homes, allow management/teleport of existing ones and deny additional creation until capacity permits. This is a deliberate policy, not a verified original downgrade implementation.

Represent unlimited as a separate flag, not arithmetic with Integer.MAX_VALUE. Define configurable display strings for unlimited max/available/free slots, remaining purchases and prices. can_buy_more is no and limit_reached is no for unlimited. Keep purchased_slots as durable P. Document placeholder output types and sentinel strings. No negative counts, overflow or unbounded inventory allocation.

## 8. Economy integrity

Vault and a registered economy provider are both required for buying; Vault alone is insufficient. Base homes remain functional without either. Isolate optional API classes so absent dependencies cannot crash plugin class loading. Log concise integration status.

Serialize GUI and command purchase requests through one per-player transaction guard. Re-read permissions, tier, price, current purchased count, remaining capacity and provider availability while guarded. Validate finite nonnegative prices; free priced slots still require legitimate capacity and permission.

Inspect the provider's withdrawal response. On failure grant nothing. On success persist exactly one purchased slot and refresh views. If persistence fails, attempt compensation and log enough transaction identity for administrator reconciliation. Vault and local storage cannot form one true distributed atomic transaction: do not falsely promise crash-proof exactly-once behavior. Use a durable intent/status record or journal to identify uncertain purchases after a crash and prevent blindly repeating debits. Explain recovery and the limits of an arbitrary economy provider.

Rapid click bursts from the same open menu must not accidentally purchase several slots. Tie a purchase action to the menu revision, invalidate it after success and reject stale repeat events; a deliberate fresh interaction can buy again if permitted. A mutex alone is insufficient if successive queued clicks are processed after it unlocks. Test GUI spam, command spam and mixed paths.

## 9. Teleport lifecycle

Recover original defaults and movement thresholds. Honor configurable warmup and cooldown, title text/timing and movement cancellation. A zero warmup must be immediate. Keep one pending teleport per player; define and document whether a new request replaces or rejects the previous request based on reference behavior.

Validate target world and home existence before scheduling and immediately before teleport. Do not carry out a stale destination after its home was edited/deleted. Record cooldown only after a successful teleport unless the original explicitly establishes another policy. Failures/cancellations must not show success.

Yaw/pitch changes alone should follow the original movement policy; if unclear, use coordinate movement only and label that decision. Define behavior for damage, death, world changes, other-plugin teleport and logout from reference evidence; otherwise cancel sessions on quit/death/external relocation to avoid unexpected late teleports, documenting added safeguards. Clean up all tasks on disable.

Where using Paper asynchronous chunk/teleport APIs, respect their thread contract and completion result. Do not claim safe-terrain search, combat integration or economy-funded teleport as original features unless discovered.

## 10. PlaceholderAPI contract

Register one persistent betterhome expansion when configured and available. Implement exactly the eleven published identifiers:

| Full placeholder | Meaning |
| --- | --- |
| %betterhome_homes% | Stored home count |
| %betterhome_max_homes% | Current entitlement limit |
| %betterhome_available% | Remaining creation capacity |
| %betterhome_has_homes% | yes/no |
| %betterhome_home_limit_reached% | yes/no |
| %betterhome_tier% | Selected tier |
| %betterhome_free_slots% | Tier free allowance |
| %betterhome_purchased_slots% | Durable purchases |
| %betterhome_can_buy_more% | Purchase availability |
| %betterhome_remaining_buyable% | Further permitted purchases |
| %betterhome_slot_cost% | Selected tier price |

Use cached immutable entitlement/statistics snapshots, not disk reads on each scoreboard request. Define null-player/offline-player and unknown-identifier behavior and test it. Avoid unsafe Bukkit access on asynchronous requests. Contain registration failures and cleanly unregister on shutdown. No PlaceholderAPI dependency should be needed to boot the basic plugin.

## 11. Configuration, storage and migration

Retain original config keys and formatting support after inspecting the JAR. Keep settings such as default-home-name, max-homes-default, teleport-warmup, teleport-cooldown and cancel-on-move if present. Add settings.world-blacklist and permission-tiers with a versioned migration. Recover original legacy pricing and permission keys; do not invent migration inputs.

All menu titles, labels, lore, messages, countdown text, sounds if present, bed color order, filler/border materials, integration switches and tier values must be configurable. Support MiniMessage and the original legacy color syntax without corrupting either. Validate material types (including actual bed materials), menu slots, numeric values and template syntax. Warn and safely default individual invalid entries; do not overwrite existing customizations with a fresh default file.

Generate a complete commented config.yml, plugin.yml and config-reference.md. If a messages.yml is introduced, migrate text from old locations and document precedence. New keys should be added without erasing administrator values; preserve comments where feasible and always create a migration backup. Migration must be idempotent, versioned and reversible via backup.

Inspect the original data folder/parser before deciding compatibility. Preserve UUIDs, names, coordinates, rotation and purchase counts. Never run conversion directly on the sole copy of player data. Create fixtures from actual observed formats, validate counts/coordinates before and after, and report malformed/unconvertible entries. Do not claim compatibility based solely on matching filenames.

A YAML-compatible repository is acceptable; use atomic temp-file replacement and serialized writes. SQLite is also acceptable if original import remains complete and recovery is documented. Choose the smallest reliable architecture that meets requirements. Separate server-thread state from persistence work; do not hand live Bukkit objects to an I/O worker. Never let an older async save overwrite newer mutations. Successful durable operations must not rely only on eventual shutdown saving.

## 12. Suggested architecture and build

Use a normal Java plugin project with Maven or Gradle wrapper and pinned versions. Suggested responsibilities: configuration/migration, home repository/service, entitlement resolver, economy purchase service, teleport manager, GUI renderer/session controller, chat sessions, command executors/completers and isolated optional integrations. Adapt structure to existing workspace conventions.

Confirm exact Paper build and Java toolchain from the owner's server logs/runtime. The reference pages contain inconsistent minimum-version claims, so test declared supported versions individually. Do not infer server compatibility from the client protocol number. Prefer public APIs and avoid NMS or version-specific reflection unless proven necessary. Do not claim legacy Spigot/Folia compatibility automatically.

Set plugin metadata and api-version correctly for the actual target. Mark optional integrations soft dependencies, keep their APIs out of the runnable JAR where appropriate, and shade only dependencies that require it. Include no secrets or unrelated downloads. The recreation needs no external telemetry or licensing server.

## 13. Required verification

Create meaningful automated tests for entitlement, transactions, migrations, input/session validation and stale-target handling. Use an appropriate mocked or real server environment for event behavior; plain logic tests alone cannot prove GUI fidelity.

| Area | Required cases and outcomes |
| --- | --- |
| Reference parity | Compare actual slots/materials/text/click behavior against audited JAR fixtures; disclose inferred later elements |
| Commands | Every alias, named teleport, default naming, completion, console input, explicit denial and conflicting command owner |
| Menus | Empty/full small menu, six-row mode, page boundaries, many homes, unlimited, deleting last entry, no transferable GUI items |
| Creation | Duplicate/overwrite semantics, invalid names, chat cancel/timeout, moving during naming, changed permissions, full entitlement |
| Editing | Draft cancel, current-location capture, coordinate/rotation save, disappeared home, delete/recreate same name, blocked target |
| Worlds | Case-insensitive blacklist on every mutation path; missing world causes clear failure without crashes |
| Tiers | All built-ins, inherited multiple permissions, custom priorities, ties, empty IDs, reload, rank upgrade/downgrade |
| Unlimited | No overflow, negative statistics, enormous page count or accidental buying |
| Purchases | Insufficient funds, response failure, no provider, disconnect, repeated same-menu clicks, mixed command/GUI requests |
| Recovery | Durable purchase success, failed persistence/refund failure, uncertain journal entry, restart, no silent repeat debit |
| Teleports | Zero/nonzero warmup, movement, rotation policy, cooldown, delete/edit during warmup, failed teleport, disable cleanup |
| Placeholders | All eleven, finite/unlimited, null/offline, absence/registration failure, negative legacy values |
| Migration | Actual old config/data fixtures, custom-value preservation, all homes/purchases retained, repeat migration, corrupt data |
| Runtime | Boot target Paper; optional dependencies absent and present; reload only if implemented; no class-loading errors |

Use the six S6 bug categories as explicit regression cases. Also test edit lookup races from S3/S4/S5 and private chat creation from S3. Visual testing must use screenshots or inventory snapshots; do not claim it was completed if only code was reviewed. Java and Bedrock via Geyser should be smoke-tested for inventory controls, especially Shift+Click access; document actual results and any Bedrock control limitation. Do not replace original controls without owner direction.

## 14. Deliverables and completion criteria

Deliver:

1. Complete maintainable source and build wrapper.
2. Runnable recreation JAR, with release filename and SHA-256.
3. Commented configuration and accurate plugin metadata.
4. README covering build, backend installation, dependency options, LuckPerms grants, command conflicts, data backup/migration and rollback.
5. docs/reference-audit.md, docs/gui-slot-map.md and docs/feature-parity.md linking each S0–S6 requirement to code, validation and evidence status.
6. Automated tests and concise test results identifying actual environment/toolchain.
7. Migration report and known limitations, particularly unavailable reference files or runtime versions.

Do not stop after describing what you would build. Implement, build, run available checks and resolve failures. If a dependency/file/runtime prevents one check, finish everything independent of it and identify the precise blocker. No TODO stubs for required features. A successful compilation is not proof of complete functionality.

Keep original menus as close as reference evidence permits. Finish with the JAR location, build command, install steps, completed feature coverage, remaining evidence gaps and validation performed. Never advertise this recreation as an official xDanArts release or pretend unavailable v1.0.5 source code was recovered.

## 15. Owner handoff checklist

The owner should provide this prompt plus the original JAR. An extracted folder helps but does not replace the JAR for metadata and bytecode inspection. If available, also provide the existing BetterHome data folder, current config, screenshots and exact survival server startup/version information. Player-data samples should be limited to what is needed for migration testing.

Start work using this document. Inspect reference/ first, then implement the complete recreation and verify it.
