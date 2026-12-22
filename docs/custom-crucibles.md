# Making your own crucible

There are three ways to add a crucible tier. All take the same fields and give the same result:

- **One file per crucible** in `config/tieredcrucibles/crucibles/` (the simplest, like Iron Jetpacks)
- **KubeJS** startup script (`kubejs/startup_scripts/`)
- **JSON file** `config/tieredcrucibles/custom_tiers.json`, with every tier in one list

For each tier, the mod registers the block and item and builds everything else on its own: model, item model, name,
loot table, crafting recipe, pickaxe and tool-level tags. These generated files go to
`config/tieredcrucibles/generated` and are loaded as a built-in pack. Don't edit them, because they are rebuilt on
every launch.

> **Restart required.** Blocks can only be registered at startup, so `/reload` and `/kubejs reload` don't add tiers.
> The script or file must be the **same on the server and every client**.

## One file per crucible

Drop a `.json` file in `config/tieredcrucibles/crucibles/`. The file name is the id, so `nether_essence.json` adds
`tieredcrucibles:nether_essence_crucible`. Give it a `color` and you don't need any textures: the crucible is
tinted that color.

`config/tieredcrucibles/crucibles/nether_essence.json`:

```json
{
  "after": "gold",
  "color": "#8B1A1A",
  "capacity": 14000,
  "speed": 3.5,
  "recipe": "mysticalagriculture:nether_essence",
  "required_mod": "mysticalagriculture"
}
```

That's a dark red Nether Essence Crucible between Gold and Diamond, made from 7 nether essence around a Gold
Crucible. The Diamond crucible's recipe now takes it instead of the Gold one. It only exists when Mystical Agriculture is
installed.

To add another crucible, copy the file and rename it. A file can name another file's tier in `after`, whatever order
the files are in.

## KubeJS

`kubejs/startup_scripts/crucibles.js`:

```js
TieredCruciblesEvents.registerTiers(event => {
  event.create({
    id: 'obsidian',
    name: 'Obsidian Crucible',
    after: 'diamond',
    capacity: 24000,
    speed: 5,
    textures: {
      side: 'minecraft:block/obsidian',
      inside: 'minecraft:block/crying_obsidian'
    },
    recipe: '#c:obsidians',
    strength: 25,
    resistance: 1200,
    sound: 'stone',
    tool: 'diamond',
    fire_resistant: true
  })
})
```

Call `event.create` once per tier. Tiers from `custom_tiers.json` and the `crucibles/` folder are added first, so a
script can place a tier `after` one of them.

## JSON file

The mod creates `config/tieredcrucibles/custom_tiers.json` empty on first launch, next to
`custom_tiers.example.json` (the same Obsidian crucible) to copy from.

```json
{
  "tiers": [
    {
      "id": "obsidian",
      "name": "Obsidian Crucible",
      "after": "diamond",
      "capacity": 24000,
      "speed": 5.0,
      "textures": {
        "side": "minecraft:block/obsidian",
        "inside": "minecraft:block/crying_obsidian"
      },
      "recipe": "#c:obsidians",
      "strength": 25,
      "resistance": 1200,
      "sound": "stone",
      "tool": "diamond",
      "fire_resistant": true
    }
  ]
}
```

Both examples add `tieredcrucibles:obsidian_crucible` between Diamond and Netherite. Its recipe is 7 obsidian around a
Diamond Crucible. The Netherite crucible's smithing recipe now takes the Obsidian Crucible instead of the
Diamond one, so the chain stays unbroken.

## Fields

| Field | Required | Default | Meaning |
|---|---|---|---|
| `id` | yes (no in `crucibles/`, where it comes from the file name) | | Lowercase `a-z`, `0-9`, `_`. The block becomes `tieredcrucibles:<id>_crucible`. Also the tier name used in `min_tier`, configs and `tier_enabled`. |
| `name` | no | from `id` | Display name (`"Obsidian Crucible"`). Jade and JEI show it without " Crucible". |
| `after` | no | last | The tier this one comes after (`"diamond"`, or another custom id). In `custom_tiers.json` and KubeJS, that custom tier must be defined **above** it. Without it the tier is the strongest. |
| `capacity` | no | `8000` | mB of fluid + unmelted solids (1,000 to 1,000,000). |
| `speed` | no | `2.0` | Melt speed multiplier. |
| `energy_per_tick` | no | `0` | FE used each tick while melting. `0` means no power needed. |
| `color` | no | | Hex color like `"#8B1A1A"`. Tints the crucible. Without `textures` it tints a plain metal texture. |
| `textures.side` | if no `color` | | Texture for the outer sides, e.g. `minecraft:block/obsidian`. |
| `textures.top` / `bottom` / `inside` | no | `side` | Rim, underside and inner walls. |
| `recipe` | no | none | Item (`minecraft:obsidian`) or tag (`#c:obsidians`) placed around the tier below, cauldron shape. Leave it out to make your own recipe with KubeJS or a datapack. |
| `strength` | no | `5` | Mining time (iron block is 5, obsidian 50). |
| `resistance` | no | `6` | Explosion resistance. |
| `sound` | no | `metal` | `stone`, `metal`, `copper`, `netherite`, `wood`, `glass`, `deepslate`, `amethyst`. |
| `tool` | no | `stone` | Minimum pickaxe: `none`, `stone`, `iron`, `diamond`. |
| `fire_resistant` | no | `false` | Item survives lava and fire like netherite. |
| `required_mod` | no | | Mod id. Without that mod the tier is not registered at all, so one config works with and without it. |

`capacity`, `speed` and `energy_per_tick` are only the starting values. After the first launch the tier gets its own
section in the server config, like the built-in tiers, and that is where you tune it (see
[Editing existing crucibles](editing-crucibles.md)).

## Your own textures

Any texture from any loaded mod or resource pack works. To use a new one, add it with a resource pack or KubeJS:

```
kubejs/assets/mypack/textures/block/void_crucible_side.png
```

```json
"textures": { "side": "mypack:block/void_crucible_side" }
```

## Ordering several tiers

Tiers are placed in the order they are defined. Two tiers with the same `after` keep that order:

```json
{
  "tiers": [
    { "id": "tin",    "after": "copper", "textures": { "side": "mypack:block/tin_block" },    "recipe": "#c:ingots/tin" },
    { "id": "bronze", "after": "tin",    "textures": { "side": "mypack:block/bronze_block" }, "recipe": "#c:ingots/bronze" }
  ]
}
```

That gives Copper → Tin → Bronze → Iron. Iron's recipe now uses the Bronze Crucible.

## Melting recipes for a custom tier

Use the id as `min_tier`:

```json
{ "type": "tieredcrucibles:melting", "ingredient": { "item": "minecraft:obsidian" },
  "result": { "id": "minecraft:lava", "amount": 1000 }, "min_tier": "obsidian" }
```

See [Melting recipes](melting-recipes.md).

## Removing a custom tier

Delete it from the script or file and restart. Placed crucibles of that tier disappear from worlds, like blocks from an
uninstalled mod. To keep them but stop new ones being made, set the tier to `false` in
`config/tieredcrucibles-common.toml` instead.

## Errors

A mistake stops the game at startup with a message that names where the tier came from, the tier and the problem.
For KubeJS it also shows in `logs/kubejs/startup.log`. For example:

```
config/tieredcrucibles/crucibles/nether_essence.json: color 'red' must be a hex color like "#8B1A1A"
config/tieredcrucibles/custom_tiers.json, tier 'tin': 'after' names unknown tier 'coper'
KubeJS TieredCruciblesEvents.registerTiers, tier 'obsidian': 'after' names unknown tier 'dimond'
```
