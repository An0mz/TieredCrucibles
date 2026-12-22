# Tiered Crucibles (NeoForge 1.21.1)

Crucibles that melt blocks into lava (or any fluid) using heat from the block **below** them.
There are six tiers (Fired Clay → Copper → Iron → Gold → Diamond → Netherite), plus Allthemodium when that mod is installed.
Modpacks can add their own tiers, turn tiers off, and change recipes, heat sources and tier stats with datapacks, KubeJS
or config files. Power use is optional.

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

## Customizing

Everything can be changed without code. See the [wiki](docs/README.md):

- [Making your own crucible](docs/custom-crucibles.md): new tiers from one small JSON file each (just an id, a color and a recipe), a KubeJS startup script or a single JSON list, with model, recipe and loot generated for you
- [Editing existing crucibles](docs/editing-crucibles.md): capacity, speed, power, energy-only crucibles, disabling tiers, crafting recipes
- [Melting recipes](docs/melting-recipes.md): datapacks and KubeJS
- [Heat sources](docs/heat-sources.md): data map and config overrides

## JEI and Jade

JEI has two categories: **Crucible Melting** (shows the minimum tier and heat) and **Crucible Heat Sources**
(press U on a crucible or on a heat source such as a torch). Config overrides show up there too.

Jade shows the tier, heat (red when there is none or it is too low), what is melting, melt speed in mB/t, the fluid tank and the FE buffer.

## Building and testing

The dev runs also load KubeJS, Allthemodium, Powah and their dependencies (GeckoLib, Cloth Config, GuideME) so the
powered Allthemodium tier can be tested with Powah generators and cables. They are never bundled in the jar.

```
./gradlew build              # jar in build/libs
./gradlew runClient
./gradlew runGameTestServer  # automated tests: melting, heat, heat overrides, tiers, capacity, burning, dropped items, item/fluid capabilities
./gradlew runClient -PquickPlay="New World"   # jump straight into a world
./gradlew runClient -PnoDevMods             # without the dev test mods (KubeJS, Allthemodium, Powah, ...)
```
