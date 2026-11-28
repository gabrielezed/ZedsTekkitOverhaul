# Survival 0.5.1-beta.2 — Life and Remnants of the Abyss

This candidate adds natural Diver encounters and evidence of former habitation to the approved procedural Observatory. It uses ordinary native block breaking, treasure and technology so exploration still supports diving equipment, improvised shelters and salvage without scripted progression. New interiors layer onto the existing procedural graph. The submerged setting, technology and the Custodian remain separate sources of exploration value.

## Owner dive

Open **ZTO Sunken Observatory - Life and Remnants** in **Tekkit Dev**. The marked disposable world uses seed `32022`. Put on the Mask, Flippers and a charged Tank from the platform chest, then switch to Survival to exercise natural encounters and the legitimate Custodian. Use the surface platform for preparation and the separate open-water marker for Creative Spawn Eggs. An optional interior coordinate sheet lives inside the save.

| Location | X, Y, Z |
| --- | --- |
| Diving platform | 4758, 65, 2830 |
| Natural Observatory entrance | 4758, 28, 2830 |
| Natural Diver habitat | 4771, 23, 2793 |
| Open water for the Creative Spawn Eggs | 4780, 55, 2812 |

## Native observations

The pinned test uses reobfuscated code, Forge 3.3.8.164, FML 2.2.106.176, IC2 1.97, and BuildCraft 2.2.14. Controlled dives call the natural admission schedule in loaded generated chunks. They hold position while turning the player and count successful native insertions. The timings are individual observations.

| Dive | First Diver Zombie | First Diver Skeleton |
| --- | ---: | ---: |
| Trench Y20, seed −32021 | 800 ticks | 1,400 ticks |
| Trench Y27, same column | 180 ticks | 1,020 ticks |
| Trench Y37, seed 32022 | 20 ticks | 380 ticks |
| Trench Y52, same column | 60 ticks | 780 ticks |
| Ordinary ocean Y49, same region | 1,220 ticks | 4,100 ticks |

The matched old Y42 sample ended with two Fangfish and two Divers. The candidate's Y42 sample reached two Fangfish, two Zombies and two Skeletons. The Trench retains the native Squid spawn list. Water and distance rejected the most individual candidates in the deep sample. Loaded hostile pressure rejected twelve scheduled tickets in the explicit 70-Zombie control. Peaceful admitted no wild hostiles.

Nine naturally generated sites across four seeds retained their flooded routes and deep chambers. They contained 45 chests, seven Generators, four Steam Engines, six Tanks, 20 cable segments and 29 pipe segments. Chest counts ranged from four to eight. The site with the owner walkthrough has five chests, three archives, a storage room, a collapsed chamber, a Generator, a Steam Engine and a Tank. Native sections and textured room reconstructions derive from those generated chunks.

| Verification | Status |
| --- | --- |
| Development compiler, client reobfuscation, streaming archive validation, and `local-dev` overrides | PASS |
| Natural admissions by depth, ordinary ocean comparison, Peaceful and native caps | PASS |
| Historical revisions 1–6, stamped local patrol with a distant wing unloaded, and full-site Custodian eligibility | PASS |
| Four-seed furnished routes, reverse order initial contents, empty chest and salvage persistence | PASS |
| IC2 native EnergyNet, facing, Generator container and fueled operation | PASS |
| BuildCraft native pipe types and connections, extension and item delivery, water delivery to an empty Tank, fueled Steam Engine response | PASS |
| Custodian attacks and Compression, one legitimate pearl, native Enderman drop suppression, and EE2 gates | PASS |
| Native diving gear, mask fog and lightmap, Air Compressor EU, inventory and persistence | PASS |
| Owner playthrough, in-client graphics and audible playback | NOT RUN |

Run `zto-tools/test-zto-agent.ps1 -Focus observatory -CustodianOwnerSave` to reproduce the native acceptance and export a marked save. Pass `-ObservatoryPreviewDirectory` to retain graph, section, room and TSV evidence in a specific directory. Run `artwork/tools/abyssal_scene_previews.py` on the generated room snapshots for offline views. [Ecology](../engineering/abyssal-ecology.md) · [Furnishing and loot](../engineering/observatory-furnishing.md) · [Industrial integration and crash behavior](../engineering/observatory-industrial-integration.md)
