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

In beta.1, the Trench's ordinary encounter roll succeeded once per seven 320-tick evaluations. A candidate could rise at most two blocks above the player and was rejected below Y28. A player at Y25 or lower had no possible Diver placement.

A submerged player in a saved Trench column gets independent opportunities. Fangfish keep their one-in-two ticket every 100 ticks at player Y56 and below, with 12 candidates in Y12–42. Aquatic undead get a one-in-three ticket every 120 ticks at player Y60 and below. The undead search checks at most 16 candidates per group member, tests the actual seabed and water column at Y12–56 and accepts positions 14–32 blocks away. Zombies favor the terrace search. Skeletons favor the water column and require two clear horizontal exits from their candidate. Both must have the full native submerged collision volume and stay outside the swimmer's immediate visible cone. A group roll yields a single Diver in 66% of tickets, two in 29%, and three in 5%, before placement and cap checks.

Within the loaded 48-block neighborhood the Trench permits up to two Fangfish, three Zombies, two Skeletons and six combined. Ordinary oceans keep a one-in-ten ticket per 320 ticks and a combined limit of four. Both paths count successful group insertions immediately and reject new actors at 70 loaded native hostiles. The Trench inherits the native Ocean Squid entry. Earlier Observatory layouts keep their exclusion buffer, and revisions six and seven exclude the actual occupied voxels, leaving the surrounding natural water available. The revision-seven population and readiness rules are covered in [Sunken Observatory](sunken-observatory.md).

Use `-Dzto.dev=true` and **Numpad 1 → Biome Ecology → Observatory** for the layout revision, ledger, nearest aquatic actor and local block, metadata and block light. A save marked `.zto-disposable-test` also exposes a four-species selector and fixture spawn button. Manual actors require clear submerged positions, are capped locally, and leave no persisted actor or Observatory slot.

**Wild Spawns** shows session counters for evaluations, tickets, successful species, native and local caps, habitat, depth, loaded chunks, water, clearance, ruin exclusion, distance, visibility and native insertion. See the [candidate's pinned-runtime observations](../agents/survival-051-beta2.md).
