# Abyssal ecology

Revision-three Observatory patrols use 8–12 finite slots and a minimum 160-tick successful admission interval. The station separation and view check distribute arrivals around the layout. The old sites keep their original slot counts and bit masks. See [Abyssal Enderkin](abyssal-enderkin.md) and [buried architecture](abyssal-architecture.md).

The open ocean supports rare encounters with familiar undead. The deep Trench favors predators. An Observatory discovered under layout revision two or three has a finite enderic population. Diving gear, Tekkit armor and player-made refuges give different ways to explore these habitats.

| Display name | Native registration | Habitat and role |
| --- | --- | --- |
| Abyssal Fangfish | `ZTO.AbyssalGuardian` | Deep ocean predator, with revision-one Observatory compatibility |
| Diver Zombie | `ZTO.DiverZombie` | Aquatic melee undead near Trench terraces, seabed and kelp margins |
| Diver Skeleton | `ZTO.DiverSkeleton` | Aquatic archer in open water and clearings |
| Abyssal Enderkin | `ZTO.AbyssalEnderkin` | Finite revision-two Observatory patrol |

FML assigns available runtime IDs. Each variant saves under its own native name. The diver arrow is registered as `ZTO.DiverArrow` for rendering and native entity identity. Its short flight is transient. The art and animation of the original Fangfish stay available under their original resource names. It has 20 HP, an 18-block detection radius and a 4 HP Normal lunge. Its original wind-up and recovery give a diver time to move or take cover. [Fangfish implementation](abyssal-guardian.md)

The undead inherit the classic Zombie and Skeleton classes. The attached mask, lenses, mouthpiece, tube, harness, back cylinder and fins are cosmetic model parts drawn with the current limb transforms. Their original mob textures, sounds, drops, health and armor rules remain in use. Their gaits use alternating fin kicks. The Zombie uses 3 HP Normal melee and closes slowly through loaded water. The Skeleton swims to a 3.25–6.5-block firing position, draws its visible bow for 10 ticks and uses a 46-tick cooldown. Its arrows retain the native 0.8 water drag and damage calculation. A 2.15-block launch speed and close firing range give useful underwater reach. The dedicated arrow guard limits flight to loaded chunks and at most 30 ticks.

The shared swimmer derives width and height from each creature's current collision box. It first sweeps its clearance through water, tries short local alternatives, and uses a cached path of at most 18 steps and 192 expanded nodes. Native collision resolves actual movement. A full-height diver requires more clearance than a Fangfish or Enderkin. Each species keeps its own targeting, attack and recovery behavior. Land Zombies, Skeletons and player arrows keep their native handling.

In beta.1, a swimmer at Y25 or lower could never get a Diver encounter. Beta.2 restored deep placement, but Zombie and Skeleton still shared a rare ticket, each species had a low local cap and the combined Trench population stopped at six. A loaded population of 70 native hostiles could deny every Trench admission.

Beta.4 replenishes wildlife around a submerged Survival player in a saved Trench column. Each species has its own offset schedule and a bounded search through already loaded chunks.

| Species | Ticks between opportunities | Local cap | Group roll |
| --- | ---: | ---: | ---: |
| Diver Zombie | 180 | 4 | 1–2 |
| Diver Skeleton | 200 | 3 | 1–2 |
| Abyssal Fangfish | 220 | 3 | 1–2 |
| Combined | — | 8 | — |

The local census uses the player's box expanded by 48 blocks. The admission budget leaves one opening for each other species currently absent. Groups first try their preferred habitats, with an opportunity to use other Trench water. Zombies stay near actual solid support, Skeletons choose higher water with room for their full body and Fangfish favor the lower water column. Sites near a submerged overhang can supply a separate pocket. Leaders start 21–46 blocks from the swimmer, with the visible forward cone excluded inside 36 blocks. Followers are spaced around the leader. The normal swimming and despawn code owns the actors after successful native insertion. The initial beta.4 playtest used a combined cap of 18. The owner observed sustained crowding, so the updated candidate reduces the admission budget and gives each group more time to disperse. Existing wildlife remains subject to normal despawning.

The independent Trench budget applies even when native hostile counts are high. The ordinary Ocean path keeps its one-in-ten ticket per 320 ticks, four-actor combined cap and native hostile gate. The Trench inherits the native Ocean Squid entry. Earlier Observatory layouts keep their exclusion buffer, and newer layouts exclude their actual occupied voxels. Finite wildlife and Custodian readiness remain governed by the [Sunken Observatory](sunken-observatory.md).

Use `-Dzto.dev=true` and **Numpad 1 → Biome Ecology → Observatory** for the layout revision, ledger, nearest aquatic actor and local block, metadata and block light. A save marked `.zto-disposable-test` also exposes a four-species selector and fixture spawn button. Manual actors require clear submerged positions, are capped locally, and leave no persisted actor or Observatory slot.

**Wild Spawns** shows the live local census and session counts for per-species cycles, candidate attempts and successful insertions. Rejection counters cover caps, habitat preference, unloaded chunks, water, clearance, ruin exclusion, distance, visibility and native insertion. See the [candidate walkthrough](../agents/survival-051-beta4.md).
