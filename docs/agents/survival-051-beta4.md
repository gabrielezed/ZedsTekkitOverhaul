# Survival 0.5.1-beta.4 — The Living Abyss

The expedition now has destinations outside the Observatory. The underwater equipment and native Tekkit progression remain the means of reaching them. Seabed geography, stored Trench membership and Observatory records remain the integration points for future sites and fauna.

## Landscape

| Habitat | Natural composition | Wildlife preference |
| --- | --- | --- |
| Abyssal Woodland | Asymmetric mineralized trees, rooted branches, porous crowns, kelp and open swimming leads | Diver Zombie |
| Coral Fields | Branching petrified coral with living fan coral, sponges, ribbon algae and occasional Ghost Anemones | Divers use the water between colonies |
| Fossil Graveyard | Partially buried Shellstone vertebrae and repeated ribs among older fossil banks and strata | Open gaps admit roaming wildlife |
| Deep Vent Fields | Tapered stone stacks with mineral vents, sparse bubble plumes and small colonies | Abyssal Fangfish |
| Abyssal Expanse | Open water, escarpments and occasional bridges with a swim-through gap | Diver Skeleton |

The habitat names summarize independently warped continuous fields. Native biome IDs still distinguish the Abyssal Trench and ordinary Ocean. Landmark plans use world-space anchors, native terrain support and submerged source cells. See the [provider contract](../engineering/abyssal-worldgen.md) and [artwork pipeline](../../artwork/README.md).

## Population and migration

The Trench grants an independent group opportunity to Zombie, Skeleton and Fangfish every 100, 120 and 140 ticks, respectively. The loaded 48-block census admits up to 10 Zombies, 6 Skeletons, 5 Fangfish and 18 combined. It reserves capacity for up to two of each other species. Spawn points follow seabed and water volume, with tighter sight restrictions near the swimmer and spaced group members. The same rules apply in older saved Trench chunks. [Aquatic ecology and diagnostics](../engineering/abyssal-ecology.md)

A newly admitted Custodian has 150 HP. The Hunter starts at 75 HP. Existing actors keep their saved absolute health and recorded phase. Existing defeat records continue to be terminal. [Custodian and rewards](../engineering/abyssal-custodian.md)

## Owner playtest

Extract the marked **ZTO The Living Abyss** directory into the installed **Tekkit Dev** instance’s `minecraft/saves` directory. Use a fresh copy for each balance comparison. **Dive locations.txt** lists native waypoints and the directions to look. Seed 32022 starts at the equipment platform at **-2327, 65, -329**.

1. Take a mask, flippers and charged tank from the platform chest. Bring spare tanks and the boat. Follow the coordinates at the surface, then descend to the listed water waypoint and look toward the formation.
2. Spend several minutes swimming through woodland, open corridors and deeper rock. Record which species you see and how often they appear ahead of you. With `-Dzto.dev=true`, open **Numpad 1 → Biome Ecology → Wild Spawns** to read nearby counts, opportunities, candidate tests, successful arrivals and rejection reasons.
3. Swim beneath a rock bridge and through a crown. Check that the crown uses ordinary oxygen and lets you swim through, while the trunk stops movement. Harvest and re-place the crown and wood on a disposable copy, then save and reopen. Check bubbles, highlights and silhouettes with and without the mask.
4. Enter the Observatory at **-2327, 33, -329**. The sanctuary entrance is **-2358, 17, -294**. Start with the iron sword or bow. Retreat after the Hunter transition and return to check that the same damaged Custodian is waiting.

The generated map and textured snapshots are offline views of native terrain. They can show composition and coordinate relationships. In-game visuals, live audio and manual Survival acceptance are **NOT RUN**.
