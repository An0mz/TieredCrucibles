# Melting recipes

Recipe type `tieredcrucibles:melting`. One item goes in, a fluid amount comes out.

```json
{
  "type": "tieredcrucibles:melting",
  "ingredient": { "tag": "c:cobblestones/normal" },
  "result": { "id": "minecraft:lava", "amount": 250 },
  "min_tier": "fired",
  "min_heat": 0
}
```

| Field | Required | Meaning |
|---|---|---|
| `ingredient` | yes | Any ingredient (`item`, `tag`, ...). |
| `result` | yes | Any fluid and its amount in mB. A crucible holds one fluid at a time. |
| `min_tier` | no (`fired`) | Weakest crucible that can melt it. Any tier id, custom ones too. |
| `min_heat` | no (`0`) | Heat needed below the crucible. |

## Defaults

| Input | Lava | Minimum tier |
|---|---|---|
| Cobblestone, stone, andesite, diorite, granite, deepslate, tuff | 250 mB | Fired |
| Magma block | 1000 mB | Fired |
| Blackstone | 500 mB | Iron |
| Netherrack | 1000 mB | Iron |
| Obsidian | 1000 mB | Diamond |

They live in `data/tieredcrucibles/recipe/melting/`. A datapack file with the same path replaces one.

## KubeJS (`kubejs/server_scripts/crucibles.js`)

```js
ServerEvents.recipes(event => {
  event.remove({ id: 'tieredcrucibles:melting/cobblestone' })
  // event.remove({ type: 'tieredcrucibles:melting' })  // remove every default

  const melt = (id, ingredient, fluid, amount, tier, minHeat) =>
    event.custom({
      type: 'tieredcrucibles:melting',
      ingredient: ingredient,
      result: { id: fluid, amount: amount },
      min_tier: tier ?? 'fired',
      min_heat: minHeat ?? 0
    }).id(id)

  melt('kubejs:crucible/cobble', { tag: 'c:cobblestones' }, 'minecraft:lava', 100)
  melt('kubejs:crucible/netherrack', { item: 'minecraft:netherrack' }, 'minecraft:lava', 500, 'iron', 3)
  melt('kubejs:crucible/ice', { item: 'minecraft:ice' }, 'minecraft:water', 1000)
})
```

Run `/reload` to apply. JEI shows every melting recipe with its minimum tier and heat.
