# Observatory furnishing

Revision seven furnishes the admitted revision-six graph. Frozen piece descriptors and site identity determine room roles. Separate seeded choices control the composition, machine selection, damage and each chest's loot. The pass leaves the turning vestibule, stairs, main swim lanes, paired apertures, the Custodian antechamber and the arena open. It repeats the two-block-water connectivity check with furniture occupying its planned volume.

| Role | Composition |
| --- | --- |
| Archive | Vanilla bookshelves in broken rows, iron bars and a reading or storage bay. |
| Storage | Wooden stacks, a sparse barred bay and reachable single chests. |
| Workshop | Crafting bench, work surface, glass and a modest supply cache. |
| Power room | A short insulated copper run with a possible empty IC2 Generator. A cramped annex can retain a shorter fragment. |
| Pump room | A Stone Waterproof Pipe run, a possible empty Tank and a separate Cobblestone Transport Pipe supply run. Some installations have an inactive Steam Engine. |
| Gallery and cistern | Sparse bars and glass, or a broken cable along a wall. The cistern keeps its basin and swim lane. |
| Collapsed chamber | Small mossy rubble piles and damaged grates. Selected chambers have surviving storage. |
| Quiet | Open water and the underlying architectural composition. |

Industrial installations occupy one or two eligible rooms where the frozen layout permits. Per site the catalog offers at most one Generator, one Steam Engine and one Tank. Layout and damage can leave water or disconnected fragments. Cable and pipe runs are limited to short lengths and follow the owning chunk's interior. Chests sit below two clear interaction cells with a swim approach on the front. Rooms can be mined, cleared and revisited using ordinary sandbox mechanics.

## Native treasure

The builder uses Minecraft 1.2.5 `StructurePieceTreasure` and `WeightedRandom`, the weighted vocabulary used by the native mineshaft. Each ordinary `TileEntityChest` receives two to five seeded rolls in distinct inventory slots. The site budgets up to eight chests based on room count. Native inventory state owns all subsequent changes.

Numbers below are selection weight, followed by quantity range in parentheses. A weight-one roll removes all remaining weight-one entries from that chest. The effective registered item and metadata determine the stack limit.

| Pool | Items |
| --- | --- |
| General | Coal 13 (1–4), iron ingot 10 (1–3), redstone 9 (1–4), string 7 (1–3), lapis 4 (1–3), gold ingot 3 (1–2), iron pickaxe 1 (1), diamond 1 (1). |
| Archive additions | Book 25 (1–4), paper 19 (2–6), ink sac 7 (1–2). |
| Power and workshop additions | Copper 14 (1–4), tin 12 (1–4), rubber 9 (1–3), refined iron 7 (1–2), insulated copper cable 7 (1–3), tin cable 3 (1–3), empty cell 5 (1–2), empty RE-Battery 2 (1), Electronic Circuit 2 (1), Advanced Circuit 1 (1). |
| Pump and cistern additions | Wooden Gear 10 (1–2), Stone Gear 8 (1–2), Iron Gear 4 (1), Gold Gear 1 (1), waterproofing 8 (1–3), Cobblestone Transport Pipe 9 (1–4), Stone Waterproof Pipe 6 (1–2). |
| Storage additions | Bread 6 (1–2), paper 6 (1–4), copper 7 (1–3), Stone Gear 5 (1). |

The local allowlist excludes pearls, eyes, high-tier machines, EE2 progression skips and Creative items. Optional mod entries require a resolved registered identity. The existing [pearl rules](ender-pearl-scarcity.md) and [industrial lifecycle](observatory-industrial-integration.md) govern the rest of the expedition.
