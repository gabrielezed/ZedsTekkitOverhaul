# Codebase architecture

## Repository layout

```text
src/minecraft/zed/
├── gui/advanced_table.png
├── models/foundry_rotor.obj
├── textures/foundry_rotor.png
└── tekkitoverhaul/
    ├── mod_ZedsTekkitOverhaul.java
    ├── crafting/
    │   ├── AdvancedCraftingManager.java
    │   ├── AdvancedCraftingRegistry.java
    │   ├── BlockAdvancedCraftingTable.java
    │   ├── BlockFoundry.java
    │   ├── ContainerAdvancedCraftingTable.java
    │   └── GuiAdvancedCraftingTable.java
    ├── machine/FoundryRotorState.java
    ├── render/
    │   ├── TileEntityFoundryVisual.java
    │   ├── model/ (OBJ loader and mesh model)
    │   └── client/ (legacy Tessellator and TESR)
    ├── multiblock/ (pattern, Foundry ring, World adapter)
    ├── emc/ (catalog, profile validation, rules, EE2 adapter)
    └── integration/
        ├── ee2/
        │   ├── EE2FuelIntegration.java
        │   ├── EE2ItemResolver.java
        │   └── IC2EmcIntegration.java (inactive experiment)
        └── inventory/
            ├── DistributionPlanner.java
            └── DragDistributionIntegration.java
```

## Bootstrapping

`mod_ZedsTekkitOverhaul` extends the legacy `BaseMod`. Its `load()` registers advanced crafting and distillation and enables a game-tick hook. `modsLoaded()` resolves EE2 fuels and `addFuel()` forwards burn-time queries. The tick callback delegates to the EMC module, which applies compatibility defaults or the selected profile. The experimental IC2 EMC mapping has no bootstrap caller.

## Advanced crafting

- `AdvancedCraftingRegistry`: Forge configuration, numeric block IDs (defaults **3000/3001**), block registration, vanilla 2×2 recipe and one 5×5 recipe.
- `AdvancedCraftingManager`: recipes in a **fixed 5×5 grid**, with exact item ID and metadata matching; blank pattern cells must remain empty. This is not vanilla CraftingManager or an ore dictionary implementation.
- `ContainerAdvancedCraftingTable`: 25 inputs, one result, player inventory and vanilla `SlotCrafting` ingredient consumption.
- `GuiAdvancedCraftingTable`: a **212×236** GUI backed by `/zed/gui/advanced_table.png` in a 256×256 texture.
- `BlockFoundry`: placeable prototype with vanilla furnace textures and a small, animated OBJ rotor. The rotor has persistent NBT state and right-click pause/resume; **there is no machine inventory, energy use or processing yet**. On the multiblock feature branch, a temporary eight-Stone 3×3 ring validator is used for formation testing. See [multiblock validator](multiblock-validator.md).

The Foundry test recipe uses **16 smooth Stone** on the perimeter of the 5×5 grid, with the nine interior cells empty. The Advanced Crafting Table uses four vanilla crafting tables in a 2×2.

## Separation boundaries

- Keep world logic, recipe matching, inventory handling and rendering in separate classes.
- Keep dependency-specific access behind integrations or adapters.
- Avoid growing the `BaseMod` entry point into a feature implementation.
- The generic `StructurePattern` and its Minecraft `WorldBlockView` adapter provide the first testable structure validator. Its temporary eight-Stone ring is not the final Foundry design. Machines still need dedicated controllers, processing, energy and synchronization layers.

## Module ownership

| Owner | Current responsibility |
| --- | --- |
| `mod_ZedsTekkitOverhaul`, `config` | Bootstrap and typed startup settings. Edit `minecraft/config/ZedsTekkitOverhaul.cfg`. [Configuration](configuration.md) |
| `lunar`, `lunar.client` | Eight-day calendar, natural events, alignment, replay watermark, save and dimension lifecycle. [Lunar contract](lunar-cycle-implementation.md) |
| `assault` | Shared major admission, site-bound tactics and local test siege commands, full-moon PLAYER_ASSAULT with frozen regional wave and vanilla slot plans, first-quarter and waxing-gibbous patrols, bounded outdoor placement. [Site tactics](survival-040-alpha2.md) · [Lunar placement](survival-021-implementation.md#lunar-placement-on-irregular-terrain) |
| `territory` | Qualified activity sampling, bounded Overworld save data, lazy decay and biome-aware local threat. Ordinary hostile caps can rise with blended activity. `assault` can use one frozen assessment at natural admission. [0.2.1 implementation](survival-021-implementation.md) |
| `settlement` | Manual and Quarry provenance, loaded construction surveys, site registry and independent local protection. Recognition reads Territorial Activity. [0.3 implementation](survival-030-implementation.md) |
| `survival`, `equipment` | Local bed anchors, equipped mobs and five Enderkin roles. Ordinary Enderkin substitutions default to on with the matching agent. Lunar substitutions are opt-in. All five Creative eggs remain available. [Enderkin ecology](survival-021-implementation.md#ordinary-enderkin-ecology) |
| `survival.aerial` | Fugl wildlife and staggered dives, Skelebird nocturnal crossing passes, bounded full-moon air slots and Electric Jetpack weather faults. [Fugl and jetpack](survival-022-aerial-predator.md) · [Skelebird](survival-022-skelebird.md) |
| `creative`, `crafting`, `integration.inventory` | Asset-backed Creative UI, crafting assistance and legacy mouse dispatch. [Creative guide](../engineering/creative-inventory-backport.md) |
| `hopper`, `render`, `power`, `distillation`, `fluids`, `emc` | Experimental machines, Foundry visuals and pack adapters. Preserve IDs, NBT and economic behavior. [Integration boundaries](integrations.md) |
| `exploration.underwater` | Diving equipment, persistent item oxygen, water-specific hooks and the LV Air Compressor. [Underwater equipment](survival-051-alpha1.md) |
| `exploration.motorboat` | Gasoline-powered travel, recoverable fuel tank, native boat hull and fueling container. [Motorboat](../engineering/motorboat.md) |
| `exploration.expedition` | Ship-local construction, native moving-platform contacts, Diesel navigation and bounded onboard inventory and LV adapters. [Expedition Boat](../engineering/expedition-boat.md) |
| `devbridge`, lunar debug views | Numpad 1 opens the local Debug Hub. Dev Bridge provides optional observations and gated disposable-world tools. [Diagnostics protocol](dev-bridge.md) |
