# Heat sources

A crucible gets its heat from the block directly **below** it. Blocks with a `lit` property (campfires, furnaces,
...) only give heat while lit.

| Block | Heat |
|---|---|
| Torch, wall torch, soul torch, lanterns | 1 |
| Campfire, soul campfire, magma block | 2 |
| Fire, soul fire, lava | 3 |

There are two ways to change heat. When both set the same block, the config wins.

## 1. Data map (datapacks, KubeJS)

`data/tieredcrucibles/data_maps/block/heat_sources.json`. With KubeJS:
`kubejs/data/tieredcrucibles/data_maps/block/heat_sources.json`.

```json
{
  "values": {
    "minecraft:blast_furnace": 3,
    "mekanism:heat_generator": { "heat": 4 },
    "#minecraft:fire": { "heat": 3 }
  },
  "remove": ["minecraft:lantern", "minecraft:soul_lantern"]
}
```

Keys are blocks or `#tags`. Files from different packs **merge**. Add `"replace": true` at the top to drop the
defaults first. Run `/reload` to apply.

## 2. Server config (`serverconfig/tieredcrucibles-server.toml`)

```toml
[heat]
overrides = ["minecraft:lava=10", "#minecraft:campfires=4", "minecraft:torch=0"]
multiplier = 1.0
```

`"block=heat"` or `"#tag=heat"`. `0` turns a source off. `multiplier` scales every heat value. Applies live.

## Checking

- JEI: press U on a crucible or a heat block to open **Crucible Heat Sources**.
- Heat blocks show "Crucible heat: N" in their item tooltip (`show_heat_tooltip` in `config/tieredcrucibles-client.toml`).
- Jade shows the crucible's current heat, red when it is too low.
- Power can add heat too: see `energy_heat` in [Editing existing crucibles](editing-crucibles.md#energy-only-crucibles).
