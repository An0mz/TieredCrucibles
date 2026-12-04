# Tiered Crucibles (NeoForge 1.21.1)

Crucibles that melt blocks into lava (or any fluid) using heat from the block **below** them.
There are six tiers (Fired Clay → Copper → Iron → Gold → Diamond → Netherite). Recipes, heat sources and tier stats can all be changed with
datapacks, KubeJS or the config file. Power use is optional.

## How it plays

1. Craft an **Unfired Crucible** from 7 clay balls and smelt it in a furnace to get a **Fired Crucible**.
   Put it on top of a heat source (torch, campfire, magma, lava, ...).
2. Right-click it with something meltable (cobblestone by default). Sneak + right-click puts in the whole stack.
   Hoppers and item pipes can feed it from any side, and meltable items thrown into it get pulled in.
3. Solids melt at `heat × base_melt_rate × tier speed` mB per tick.
4. Take the fluid out with a bucket, or pull it with any pipe. Fluid can't be pumped **in**.
5. Right-click with an empty hand to see fluid, solid, heat and energy.
6. A comparator reads how full the tank is.

A crucible holds one fluid at a time. Fluid and unmelted solids share the capacity (like Ex Nihilo), so a crucible full of
lava won't take more cobble until you drain it. Anything standing in a crucible with **any** lava in it catches fire
and takes damage, like a lava cauldron.

### Default tiers

| Tier | Capacity | Speed | Recipe |
|---|---|---|---|
| Fired Clay | 4,000 mB | ×1 | Smelt an Unfired Crucible (7 clay balls, cauldron shape) |
| Copper | 6,000 mB | ×1.5 | Fired crucible surrounded by 7 copper ingots |
| Iron | 8,000 mB | ×2 | Copper crucible + 7 iron ingots |
| Gold | 12,000 mB | ×3 | Iron crucible + 7 gold ingots |
| Diamond | 16,000 mB | ×4 | Gold crucible + 7 diamonds |
| Netherite | 32,000 mB | ×6 | Smithing: netherite template + diamond crucible + netherite ingot |
| Allthemodium | 64,000 mB | ×10, **250 FE/t** | Netherite crucible + 7 allthemodium ingots. Only exists when Allthemodium is installed |

### Default heat

torch / wall torch / soul torch / lanterns **1**, campfire / soul campfire (only while lit) / magma block **2**,
fire / soul fire / lava **3**. Any heat source item shows "Crucible heat: N" in its tooltip (can be turned off in `config/tieredcrucibles-client.toml`).

### Default melting recipes

| Input | Lava | Minimum tier |
|---|---|---|
| Cobblestone, stone, andesite, diorite, granite, deepslate, tuff | 250 mB | Fired |
| Magma block | 1000 mB | Fired |
| Blackstone | 500 mB | Iron |
| Netherrack | 1000 mB | Iron |
| Obsidian | 1000 mB | Diamond |

## Config (`serverconfig/tieredcrucibles-server.toml`)

Ship pack defaults through `defaultconfigs/tieredcrucibles-server.toml`.

```toml
[general]
base_melt_rate = 1.0        # mB per tick per point of heat
sneak_inserts_stack = true
hot_fluid_burns = true      # burn entities standing in lava (or any fluid at least burn_temperature hot)
burn_temperature = 1000     # Kelvin; lava is 1300, water 300
accept_dropped_items = true # pull meltable dropped items in

[heat]
overrides = ["minecraft:lava=10", "#minecraft:campfires=4", "mekanism:heat_generator=6", "minecraft:torch=0"]
multiplier = 1.0           # every heat value is multiplied by this

[fired]                     # same keys under [copper] [iron] [gold] [diamond] [netherite] [allthemodium]
capacity = 4000            # fluid + unmelted solids
speed = 1.0
min_heat = 0                # crucible won't melt below this heat
energy_per_tick = 0         # > 0 means it needs FE to melt
energy_capacity = 100000
energy_heat = 0             # heat given by power; > 0 = works with no heat source (energy only)
```

**Heat in the config:** `[heat] overrides` beat the data map below. Use `"block=heat"` or `"#tag=heat"`, and `0` turns a source off. So `"minecraft:lava=10"` makes lava 10 instead of 3. The file reloads while the game is running.

**Power:** set `energy_per_tick` above 0 for a tier. That crucible then accepts FE from any side, uses that much
each tick while melting, and stops when the buffer is empty. Heat is still needed too.

**Energy-only crucible:** also set `energy_heat` above 0. While the crucible has enough FE, power counts as that
much heat, so it works with nothing underneath. A heat source below still adds on top. Example for the
Allthemodium tier: `energy_per_tick = 250`, `energy_heat = 10` melts at 100 mB/t with no heat source.

## Melting recipes: `tieredcrucibles:melting`

```json
{
  "type": "tieredcrucibles:melting",
  "ingredient": { "tag": "c:cobblestones/normal" },
  "result": { "id": "minecraft:lava", "amount": 250 },
  "min_tier": "fired",
  "min_heat": 0
}
```

`min_tier` (`fired` | `copper` | `iron` | `gold` | `diamond` | `netherite`) and `min_heat` are optional. Any fluid works as the result.

### KubeJS (`kubejs/server_scripts/crucibles.js`)

```js
ServerEvents.recipes(event => {
  // remove a default
  event.remove({ id: 'tieredcrucibles:melting/cobblestone' })
  // or all of them
  // event.remove({ type: 'tieredcrucibles:melting' })

  const melt = (id, ingredient, fluid, amount, tier, minHeat) =>
    event.custom({
      type: 'tieredcrucibles:melting',
      ingredient: ingredient,
      result: { id: fluid, amount: amount },
      min_tier: tier ?? 'fired',
      min_heat: minHeat ?? 0
    }).id(id)

  melt('kubejs:crucible/cobble', { tag: 'c:cobblestones' }, 'minecraft:lava', 100, 'fired')
  melt('kubejs:crucible/netherrack', { item: 'minecraft:netherrack' }, 'minecraft:lava', 500, 'iron', 3)
  melt('kubejs:crucible/water_from_ice', { item: 'minecraft:ice' }, 'minecraft:water', 1000, 'fired')

  // change how crucibles are crafted
  event.remove({ output: 'tieredcrucibles:iron_crucible' })
  event.shaped('tieredcrucibles:iron_crucible', ['I I', 'ICI', 'III'], {
    I: 'minecraft:iron_ingot', C: 'tieredcrucibles:fired_crucible'
  })
})
```

## Heat sources: data map `tieredcrucibles:heat_sources`

Heat comes from a NeoForge data map on blocks (the config overrides above take priority). Keys can be blocks or `#tags`. A block with a `lit` property
(campfires, furnaces, ...) only gives heat while it's lit.

The easiest way with KubeJS is to put a JSON file in `kubejs/data` (KubeJS loads it as a datapack):

`kubejs/data/tieredcrucibles/data_maps/block/heat_sources.json`

```json
{
  "values": {
    "mekanism:heat_generator": { "heat": 4 },
    "minecraft:blast_furnace": 3,
    "#minecraft:fire": { "heat": 3 },
    "minecraft:torch": { "heat": 2 }
  },
  "remove": ["minecraft:lantern", "minecraft:soul_lantern"]
}
```

Files with the same name in different packs **merge**. Add `"replace": true` at the top level to clear the defaults
first. Plain numbers (`"minecraft:blast_furnace": 3`) work too.

## JEI and Jade

JEI has two categories: **Crucible Melting** (shows the minimum tier and heat) and **Crucible Heat Sources**
(press U on a crucible or on a heat source such as a torch). Config overrides show up there too.

Jade shows the tier, heat (red when there is none or it is too low), what is melting, melt speed in mB/t, the fluid tank and the FE buffer.

## Building and testing

The dev runs also load Allthemodium, Powah and their dependencies (GeckoLib, Cloth Config, GuideME) so the
powered Allthemodium tier can be tested with Powah generators and cables. They are never bundled in the jar.

```
./gradlew build              # jar in build/libs
./gradlew runClient
./gradlew runGameTestServer  # automated tests: melting, heat, heat overrides, tiers, capacity, burning, dropped items, item/fluid capabilities
./gradlew runClient -PquickPlay="New World"   # jump straight into a world
./gradlew runClient -PnoDevMods             # without the dev test mods (Allthemodium, Powah, ...)
```
