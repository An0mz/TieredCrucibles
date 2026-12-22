# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- One file per custom crucible in `config/tieredcrucibles/crucibles/`. The file name is the tier id, and `after` can name a tier from any other file.
- `color` field for custom tiers. It tints the crucible, so `textures` is no longer required.

## [1.0.0] - 2026-12-04

### Added
- Six crucible tiers: Fired Clay, Copper, Iron, Gold, Diamond and Netherite, each with its own capacity and speed.
- Allthemodium crucible tier (only when Allthemodium is installed) that needs 250 FE/t by default.
- `energy_heat` tier config: power acts as heat, allowing energy-only crucibles.
- Unfired Crucible made from clay, smelted into a Fired Crucible.
- `tieredcrucibles:melting` recipe type with optional `min_tier` and `min_heat`, usable from datapacks and KubeJS.
- Heat from the block below, defined by the `tieredcrucibles:heat_sources` block data map. Lit-state blocks only heat while lit.
- Server config for tier capacity, speed, minimum heat and optional FE use, plus heat overrides and a global heat multiplier.
- Hopper and pipe input, pipe and bucket output (drain only), comparator output.
- Thrown meltable items are pulled into the crucible.
- Entities standing in a crucible with any lava catch fire.
- Fluid and unmelted solids share capacity, so a crucible full of lava rejects new solids.
- Solid and fluid render at separate levels, so the solid sinks while it melts.
- JEI categories for melting recipes and heat sources.
- Jade tooltip with tier, heat, melting item and melt speed.
- "Crucible heat" tooltip on heat source items (client config).
- Per-tier `enabled` switch in `tieredcrucibles-common.toml`. The next tier's recipe falls back to the closest enabled tier below.
- Custom crucible tiers from KubeJS (`TieredCruciblesEvents.registerTiers`) or `config/tieredcrucibles/custom_tiers.json`, with generated models, names, loot tables and recipes.
- `tieredcrucibles:crucible_below` ingredient and `tieredcrucibles:tier_enabled` recipe condition.
- Wiki in `docs/` for making and editing crucibles.
