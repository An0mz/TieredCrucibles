# Editing existing crucibles

Everything here works the same for built-in and [custom](custom-crucibles.md) tiers.

## Stats and power: `serverconfig/tieredcrucibles-server.toml`

Each tier has its own section, named after its id. Changes apply while the game is running.

```toml
[iron]
capacity = 8000          # mB, fluid and unmelted solids share it
speed = 2.0              # melt speed multiplier
min_heat = 0             # won't melt below this heat
energy_per_tick = 0      # FE used per tick while melting, 0 = no power
energy_capacity = 100000 # FE buffer, only used when energy_per_tick > 0
energy_heat = 0          # heat given by power, see below
```

General settings for all tiers:

```toml
[general]
base_melt_rate = 1.0        # mB per tick per point of heat
sneak_inserts_stack = true  # sneak + right-click inserts the whole stack
hot_fluid_burns = true      # entities in a crucible with hot fluid catch fire
burn_temperature = 1000     # Kelvin a fluid needs to count as hot (lava 1300, water 300)
accept_dropped_items = true # pull meltable items thrown in
```

### Powered crucibles

Set `energy_per_tick` above 0. The crucible then takes FE from cables on any side, uses that much each tick while
melting and stops when it runs out. It still needs heat.

### Energy-only crucibles

Also set `energy_heat` above 0. While powered, the crucible counts that as heat, so it works with nothing under it.
A heat source below adds on top.

```toml
[allthemodium]
energy_per_tick = 250
energy_heat = 10     # 10 heat × 1.0 × speed 10 = 100 mB/t with no heat source
```

## Turning tiers off: `config/tieredcrucibles-common.toml`

```toml
[tiers]
fired = true
copper = false   # copper crucible is gone from recipes, JEI and the creative tab
iron = true
```

Needs a restart. A disabled tier loses its crafting recipe, and the next tier is made from the closest enabled tier
below instead: with Copper off, the Iron Crucible is crafted from a Fired Crucible. If every tier below is off, the
Unfired Crucible is used. Crucibles already placed keep working.

## Changing how a crucible is crafted

The recipes are normal datapack recipes with ids like `tieredcrucibles:iron_crucible`. Override one with a file at the
same path in a datapack (`data/tieredcrucibles/recipe/iron_crucible.json`), or use KubeJS:

```js
ServerEvents.recipes(event => {
  event.remove({ id: 'tieredcrucibles:iron_crucible' })
  event.shaped('tieredcrucibles:iron_crucible', ['I I', 'ICI', 'III'], {
    I: 'minecraft:iron_block',
    C: 'tieredcrucibles:copper_crucible'
  })
})
```

Generated recipes for custom tiers can be removed the same way (`tieredcrucibles:obsidian_crucible`). Or leave out
`recipe` in `custom_tiers.json` and none is made.

### Keeping the chain working when tiers are disabled

The built-in recipes use two helpers you can reuse in your own JSON recipes:

- Ingredient `{ "type": "tieredcrucibles:crucible_below", "tier": "iron" }` matches the closest **enabled** crucible
  below Iron (or the Unfired Crucible).
- Condition `{ "type": "tieredcrucibles:tier_enabled", "tier": "iron" }` only loads the recipe while Iron is enabled.

```json
{
  "neoforge:conditions": [ { "type": "tieredcrucibles:tier_enabled", "tier": "iron" } ],
  "type": "minecraft:crafting_shaped",
  "pattern": ["X X", "XCX", "XXX"],
  "key": {
    "X": { "item": "minecraft:iron_block" },
    "C": { "type": "tieredcrucibles:crucible_below", "tier": "iron" }
  },
  "result": { "id": "tieredcrucibles:iron_crucible" }
}
```

In KubeJS, pass the same JSON to `event.custom({...})`.

## Names and textures

Built-in crucibles are normal blocks, so a resource pack can change them:

- Names: `assets/tieredcrucibles/lang/en_us.json` (`"block.tieredcrucibles.iron_crucible": "Steel Crucible"`)
- Look: `assets/tieredcrucibles/models/block/iron_crucible.json`, with the texture keys `side`, `top`, `bottom`, `inside`.
