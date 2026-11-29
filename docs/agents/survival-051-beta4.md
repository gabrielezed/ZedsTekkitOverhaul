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

The updated candidate grants an independent group opportunity to Zombie, Skeleton and Fangfish every 180, 200 and 220 ticks, respectively. The loaded 48-block census admits up to 4 Zombies, 3 Skeletons, 3 Fangfish and 8 combined, in groups of one or two. The admission budget reserves capacity for any other species absent from the census. Spawn points follow seabed and water volume, with tighter sight restrictions near the swimmer and spaced group members. The same rules apply in older saved Trench chunks. [Aquatic ecology and diagnostics](../engineering/abyssal-ecology.md)

A newly admitted Custodian has 150 HP. The Hunter starts at 75 HP. Existing actors keep their saved absolute health and recorded phase. Existing defeat records continue to be terminal. [Custodian and rewards](../engineering/abyssal-custodian.md)

## Owner playtest

Extract the marked **ZTO The Living Abyss - Rebalanced** directory into the installed **Tekkit Dev** instance’s `minecraft/saves` directory. Use a fresh copy to see the sparser fossil distribution. Existing explored chunks keep their generated landscape. **Dive locations.txt** lists native waypoints and the directions to look. Seed 32022 starts at the equipment platform at **-2327, 65, -329**.

| Habitat | Swim to X, Y, Z | Look toward X, Y, Z |
| --- | --- | --- |
| Abyssal Woodland | -2247, 51, -206 | -2250, 51, -188 |
| Coral Fields | -2314, 44, -229 | -2311, 44, -247 |
| Fossil Graveyard | -2261, 46, -424 | -2278, 46, -427 |
| Deep Vent Fields | -2292, 27, -137 | -2295, 27, -119 |
| Abyssal Expanse | -2553, 46, -86 | -2550, 46, -104 |

1. Take a mask, flippers and charged tank from the platform chest. Bring spare tanks and the boat. Follow the coordinates at the surface, then descend to the listed water waypoint and look toward the formation.
2. Spend several minutes swimming through woodland, open corridors and deeper rock. Record which species you see and how often they appear ahead of you. With `-Dzto.dev=true`, open **Numpad 1 → Biome Ecology → Wild Spawns** to read nearby counts, opportunities, candidate tests, successful arrivals and rejection reasons.
3. Swim beneath a rock bridge and through a crown. Check that the crown uses ordinary oxygen and lets you swim through, while the trunk stops movement. Harvest and re-place the crown and wood on a disposable copy, then save and reopen. Check bubbles, highlights and silhouettes with and without the mask.
4. Enter the Observatory at **-2327, 33, -329**. The sanctuary entrance is **-2358, 17, -294**. Start with the iron sword or bow. Retreat after the Hunter transition and return to check that the same damaged Custodian is waiting.

## Rebalance verification

The owner dive showed repeated whole skeletons in a single view and sustained nearby hostile pressure. Monumental fossils now have a separate 80-block anchor grid, with at least 61 blocks between anchors along one axis. The native seed 32021 survey measured 255 skeletal Shellstone columns across the same 784-by-784 sample that previously contained 627. Both pre-decoration terrain height channels matched. The owner save uses a shorter initial natural admission pass and the five sampled waypoints had seven or eight wild hostiles locally, compared with 18 in the first candidate.

The pinned Trench and Observatory fixtures passed again. The 220-second moving route saw three Fangfish, four Zombies and two Skeletons in native sight within 18 blocks. The first sightings came at 62, 54 and 51 seconds respectively. The installed `local-dev` mod SHA-256 is `19dfdca51d04bff38692dbbb9d98f968ef4496d28164001483a3103a7ffd09e0`. The 103 artwork, audio and model assets match the first candidate byte for byte. In-game graphical and manual Survival acceptance of the rebalance are **NOT RUN**.

## Initial build verification

- The canonical MCP compile, reobfuscation and deployment completed on JDK 8. The installed `local-dev` archive passed the 706-entry streaming check and all 25 manifest checks, including four approved local overrides. Of the installed artwork, audio and model payloads, 102 match the previous installation byte for byte. Only the shared Abyssal materials atlas changed. The installed mod SHA-256 is `730fddc1f051cdc5144955fdc4fa454f631f035e847c65405577d09586084078`. The artwork fingerprint is `1150645cd0a1ec9841cd9ff76d3be8999962e7efeb36f6f64c0bd9245bf2fb0d`.
- The pinned Tekkit Classic 3.1.2 fixture exercised native Overworld generation, reverse chunk order, Anvil, IC2 and RedPower ores and a targeted native BuildCraft oil control. Seed 32021 matched both pre-decoration height channels of the archived terrain survey. It had 174 connected wood or crown voxel faces across chunk boundaries. The 704 affected chunks averaged 12.1 ms in the measured headless run.
- The 220-second scripted submerged route exercised the FML world-end tick subscriber with native entity updates. The visitor came within 18 blocks and had native sight to five distinct Fangfish, five Zombies and three Skeletons. First sightings were at 35, 30 and 39 seconds, respectively. Stationary tests covered deep and upper water, the second seed, ordinary Ocean, the native Squid list, Peaceful and 70 already loaded native hostiles. The exported waypoints populated through the ordinary Survival scheduler with local counts of 3–5 Fangfish, 9–10 Zombies and 3–6 Skeletons.
- Anvil payloads in the exported owner ZIP contain 14 Fangfish, 41 Zombies and 21 Skeletons across the whole surveyed save, plus one Custodian. The ZIP integrity check confirmed the marker, level metadata and directions.
- Native fixtures passed recoverable block placement, crown immersion and clearance, source restoration, extended IDs, and the OptiFine mask and flooded-face checks. Observatory revisions, saved health at 80, 61 and 0 HP, 75 HP transition, historical reward, terminal defeat and EE2 policy also passed.
- Reproduce with `zto-tools/test-zto-agent.ps1 -Focus trench`, `-Focus abyssal`, `-Focus underwater` and `-Focus observatory -CustodianOwnerSave`. Render the owner volumes with `artwork/tools/abyssal_scene_previews.py`.

The generated maps and textured snapshots are offline views of native terrain. In-game visuals, live audio and manual Survival acceptance are **NOT RUN**. The primary experience criterion remains the owner dive.
