# Configuration reference

`config-version` controls idempotent upgrades. Do not lower it. Existing configuration is backed up before an older version is migrated, and missing defaults are added without replacing administrator values.

## Settings

- `default-home-name`: `/sethome` name when omitted.
- `max-homes-default`: legacy fallback when no configured tier can be used.
- `teleport-warmup`, `teleport-cooldown`: seconds; negative values are treated as zero.
- `cancel-on-move`: coordinate movement cancellation; rotation alone is ignored.
- `naming-timeout-seconds`: bounded private chat session (minimum 10 seconds).
- `world-blacklist`: case-insensitive world names blocked for creation and edits.
- `placeholder-enabled`: optional PlaceholderAPI registration switch.
- `unlimited-display`: sentinel used by unlimited numeric placeholders and GUI text.

## Permission tiers

Every child of `permission-tiers` accepts `display-name`, `permission`, `priority`, `free-slots`, `buyable-slots`, `price`, and `unlimited`. Negative counts are clamped to zero, invalid/negative/non-finite prices are rejected to zero with a warning, and ties are deterministic by tier ID. Highest effective priority wins. Built-in defaults are default 1/2/1000, VIP 3/4/800, premium 5/5/500, elite 10/6/250 and unlimited.

Purchased slots are durable lifetime entitlement. Deleting homes does not refund or decrement them. Tier downgrades preserve purchases and homes; if a player is above capacity, existing homes remain usable but new creation is refused.

## GUI and text

All `gui` materials are validated individually with safe fallbacks. `bed-colors` entries must be actual `*_BED` materials. `gui-text`, `messages`, and `teleport-title` accept MiniMessage plus legacy ampersand color/format codes. Dynamic names are validated and escaped before parsing.

Available text replacements include `<name>`, `<world>`, `<x>`, `<y>`, `<z>`, `<yaw>`, `<pitch>`, `<count>`, `<max>`, `<page>`, `<total>`, `<tier>`, `<free>`, `<purchased>`, `<remaining>`, `<price>`, `<limit>`, and `<seconds>` where relevant.

## Storage

Home data stays in `homes/<uuid>.yml`. The v2 extension adds `schema-version`, `data-version`, `purchased-slots`, and per-home `id`, `name`, `world-uuid`, and `revision`. Writes use a same-directory temporary file and atomic replacement when the filesystem supports it. `purchase-journal.yml` records economy transaction recovery state and should not be deleted until all nonterminal entries are reconciled.
