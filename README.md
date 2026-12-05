# BetterHome

BetterHome is the BMS-maintained recreation of the DonutSMP-style GUI home plugin supplied as `BetterHome-1.0-BETA.jar`. It keeps the BetterHome plugin name, command names, original menu geometry and legacy data layout, while implementing the publicly documented behavior through v1.0.5.

This is an independent recreation and is not an official xDanArts release.

## Requirements

- Paper **26.2** (compiled and smoke-tested against stable build 129)
- Java **25**
- Optional: Vault plus a registered economy provider for slot purchases
- Optional: PlaceholderAPI for the eleven `betterhome` placeholders

Do not install this JAR alongside the old BetterHome JAR or another plugin that owns `/home`, `/sethome`, or `/delhome`. Bukkit namespaced commands such as `/betterhome:home` can help diagnose command conflicts, but only one homes plugin should own player data and behavior.

## Build

```text
./gradlew clean test jar
```

On Windows use `gradlew.bat`. Gradle uses a Java 25 toolchain. The release JAR is written to `build/libs/BetterHome-1.0.0-bms.jar`.

Current release SHA-256: `DA849C3E118162211406341B8809159A1BA42454E15D94EDF49AD7DAAD23267E`.

## Install or upgrade

1. Stop the Paper backend and back up the complete `plugins/BetterHome/` folder.
2. Remove/disable the original BetterHome JAR. Keep its data folder.
3. Copy `BetterHome-1.0.0-bms.jar` into `plugins/`.
4. Start Paper. The plugin reads the original `homes/<player-uuid>.yml` files directly and adds stable IDs, world UUIDs and revisions on the next successful save.
5. Review the generated config and server log. A pre-migration configuration is copied to a timestamped `.bak` file before missing v2 keys are added.

Rollback means stopping the server, restoring the backed-up data/config directory and replacing the JAR. New-format home files retain the original `homes.<name>.world/x/y/z/yaw/pitch` fields, but always restore a backup rather than relying on forward files being accepted by an older binary.

## Commands and permissions

| Command | Permission | Purpose |
| --- | --- | --- |
| `/home`, `/homes` | `betterhome.command.home` | Open the GUI or teleport with `/home <name>` |
| `/sethome [name]` | `betterhome.command.sethome` | Create or replace a home |
| `/delhome <name>` | `betterhome.command.delhome` | Delete directly |
| `/buyhomeslot`, `/buyslot` | `betterhome.command.buyhomeslot` and `betterhome.buyhome` | Buy one permanent slot |

The old `betterhome.home`, `betterhome.sethome`, `betterhome.delhome`, `betterhome.homes.N`, and `betterhome.homes.unlimited` nodes remain compatibility aliases. `betterhome.admin` is op by default and grants unlimited entitlement. `betterhome.*` grants the full BetterHome permission set.

Example LuckPerms grants:

```text
/lp group default permission set betterhome.tier.default true
/lp group vip permission set betterhome.tier.vip true
/lp group premium permission set betterhome.tier.premium true
/lp group elite permission set betterhome.tier.elite true
/lp group admin permission set betterhome.admin true
```

Group names do not select tiers; only effective permission nodes do. Custom tiers are supported under `permission-tiers` and should have explicit, unique priorities.

## Controls

- Click an occupied bed to teleport; Shift-click it to edit.
- Click its red dye to open deletion confirmation.
- Click an empty white bed/dye, then type a name privately in chat.
- Editing is staged. Capture the current position or enter `world x y z yaw pitch`; only Save changes disk data.
- Diamond-block/cyan-dye controls show entitlement and purchase one slot. Repeated clicks from the same menu revision are rejected.

The teleport warmup cancels on coordinate movement beyond 0.3 blocks, damage, death, logout or an external relocation. Rotation alone does not cancel. A new teleport request replaces the previous pending request. Cooldown begins only after a successful teleport.

## PlaceholderAPI

`%betterhome_homes%`, `%betterhome_max_homes%`, `%betterhome_available%`, `%betterhome_has_homes%`, `%betterhome_home_limit_reached%`, `%betterhome_tier%`, `%betterhome_free_slots%`, `%betterhome_purchased_slots%`, `%betterhome_can_buy_more%`, `%betterhome_remaining_buyable%`, and `%betterhome_slot_cost%` are implemented. Boolean values are `yes`/`no`; unlimited numeric entitlement uses `settings.unlimited-display`; unknown identifiers return `null`, and a null player returns an empty string. Offline players use stored data plus the default tier because effective live permissions are unavailable.

## Purchase recovery

Purchases are serialized per player. The plugin records `PREPARED`, `DEBITED`, and terminal states in `purchase-journal.yml`. A successful withdrawal grants exactly one durable purchased slot. If saving fails, BetterHome asks the provider to refund; an unsuccessful compensation is logged as `REFUND_FAILED` for manual reconciliation. Vault and arbitrary economy providers do not offer a shared atomic transaction, so the journal identifies rather than conceals crash ambiguity.

See [configuration reference](docs/config-reference.md), [reference audit](docs/reference-audit.md), [GUI slot map](docs/gui-slot-map.md), and [feature parity](docs/feature-parity.md).
