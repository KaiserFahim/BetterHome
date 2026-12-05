# Migration verification report

Date: 2026-10-04

The supplied beta `config.yml` and a two-home YAML fixture using the exact recovered beta schema were installed into a disposable Paper 26.2 build 129 server before BetterHome 1.0.0-bms was started.

Observed results:

- Paper ran on Temurin Java 25.0.4.1 and discovered BetterHome 1.0.0-bms.
- The plugin created `config.yml.pre-bms-20261004-130040.bak` (5,290 bytes) before migration.
- `config-version: 2`, `permission-tiers`, and `settings.world-blacklist` were added.
- Both homes (`Home`, `Mine`) were retained in insertion order.
- All tested double coordinates and float rotations were retained exactly: `12.25/64/-8.75/90.5/-12.25` and `120.125/-20/33.875/180/0`.
- `schema-version`, `data-version`, nonnegative `purchased-slots`, deterministic legacy IDs, display names, world UUIDs and revisions were added.
- The server reached `Done`, then disabled BetterHome and exited cleanly with code 0.
- Vault and PlaceholderAPI were deliberately absent; the base plugin enabled without a class-loading error and reported both optional integrations unavailable.
- A repeat v2 start created no second migration backup, confirming the version gate is idempotent.

This validates the recovered format fixture, not an unseen production data folder. Back up production data before installation and compare player/home counts after the first controlled start.
