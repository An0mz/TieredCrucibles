# Tiered Crucibles wiki

Guides for modpack makers. Nothing here needs Java or a custom mod.

| Page | What it covers |
|---|---|
| [Making your own crucible](custom-crucibles.md) | Add new crucible tiers with one file each in `config/tieredcrucibles/crucibles/`, a KubeJS startup script or `custom_tiers.json` |
| [Editing existing crucibles](editing-crucibles.md) | Capacity, speed, power, disabling a tier, changing how crucibles are crafted |
| [Melting recipes](melting-recipes.md) | What goes in, what fluid comes out, with datapacks or KubeJS |
| [Heat sources](heat-sources.md) | Which blocks heat a crucible and how much |

## Where things live

| File | Kind | Reloads |
|---|---|---|
| `config/tieredcrucibles/crucibles/`, `kubejs/startup_scripts/` or `config/tieredcrucibles/custom_tiers.json` | New tiers | Restart |
| `config/tieredcrucibles-common.toml` | Turn tiers on or off | Restart |
| `serverconfig/tieredcrucibles-server.toml` (inside each world save) | Tier stats, power, heat overrides | Live |
| `config/tieredcrucibles-client.toml` | Heat tooltip on items | Live |
| datapacks / `kubejs/data` / `kubejs/server_scripts` | Recipes and heat sources | `/reload` |

To ship server config defaults with a pack, put a copy in `defaultconfigs/tieredcrucibles-server.toml`.
New worlds copy it into their `serverconfig` folder.

## Built-in tiers

From weakest to strongest. A crucible accepts any melting recipe whose `min_tier` is its own tier or lower.

| Id | Capacity | Speed | Power |
|---|---|---|---|
| `fired` | 4,000 mB | ×1 | none |
| `copper` | 6,000 mB | ×1.5 | none |
| `iron` | 8,000 mB | ×2 | none |
| `gold` | 12,000 mB | ×3 | none |
| `diamond` | 16,000 mB | ×4 | none |
| `netherite` | 32,000 mB | ×6 | none |
| `allthemodium` | 64,000 mB | ×10 | 250 FE/t (only exists with Allthemodium installed) |

A solid melts at `heat × base_melt_rate × speed` mB per tick.
