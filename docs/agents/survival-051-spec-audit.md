# Survival 0.5.1 specification audit

The audit uses the owner's copy of *The Abyss Below — Game Design Specification, Draft 0.1*. The project charter, later owner approvals and the current assignment govern changes. The implementation stays on `0.5.1-beta.2` and builds on the merged revision-seven candidate.

## Section 12 acceptance matrix

| # | Draft criterion | Status | Implementation and acceptance |
| --- | --- | --- | --- |
| 1 | Recognizable Trench in new chunks | Implemented | The pinned Default Overworld provider cuts connected ocean channels and basins. Native decoration adds exposed strata, fossils, colonies and rare landmarks. Discovery at expedition scale remains partial. |
| 2 | Ordinary ocean substantially preserved | Implemented | The terrain mask and halo constrain cuts to eligible native ocean. Vanilla water and Squid remain. The approved aquatic ecology also admits uncommon Divers in suitable ordinary ocean. |
| 3 | Five decorative blocks | Implemented | Abyssal Stone, Abyssal Bricks, Eroded Abyssal Bricks, Petrified Coral and Abyssal Lamp have owned textures and native harvesting. Silt, Shellstone, related architecture and plants extend the approved material set. The draft Lume is the Lamp. |
| 4 | Better visibility with the mask | Implemented | The helmet changes native water fog and lightmap through the pinned renderer. It has its own pane, rubber and leather recipe. The native oxygen path runs independently. |
| 5 | Finite, persistent tank oxygen | Implemented | The chest-slot tank matches the IC2 alloy/cell and leather recipe. Item NBT stores the charge. Native submersion spends one unit per eligible tick and resumes drowning when exhausted. |
| 6 | Underwater mobility from Flippers | Implemented | The shaped recipe uses Rubber Boots and four Carbon Plates. Native water thrust increases by 25%. Land and wall collision retain native behavior. |
| 7 | Air Compressor accepts EU and refills tanks | Implemented | The IC2 Compressor, four Cells and two BuildCraft Diamond Transport Pipes match the draft. The native EnergyNet sink, tank slot, charge and EU display, and tile NBT support fixed and coastal installations. One empty tank takes 1,500 EU and 75 seconds at 20 TPS. |
| 8 | Intact, explorable and inhabited Observatory | Implemented | The frozen graph, native two-cell water routes, secondary rooms, stamped patrols, finite treasure and dormant industrial furnishings remain. Revision eight adds deterministic Tangleweed beside routes and leaves the arena clear. The regional search still needs an owner trial. |
| 9 | Relevant aquatic minions | Implemented | The approved ecology combines finite, vertically mobile site Enderkin and distinct wild Fangfish, Diver Zombies and Diver Skeletons. Resonance can direct surviving local allies. Revision-one sites retain their Fangfish. |
| 10 | Readable and differentiated Custodian combat | Partially implemented | Five abilities, native hit geometry, damage reactions, bounds and persistence are in place. Adaptive melee separation, lateral and vertical ranged evasion, repositioning and posture changes address the reported weaknesses. In-game readability and balance remain owner acceptance. |
| 11 | Persistent, non-repeatable pearl opportunity | Implemented | The legitimate encounter reserves a UUID in the site record and consumes the reward before a native drop. Save/reopen, duplicate callbacks, ordinary actor reload and debug actors are covered. The item follows native fate after issue. |
| 12 | No ordinary Enderman pearl drop | Implemented | The exact native Enderman's captured drops are filtered after the native Looting roll. Existing player items and ordinary combat remain valid. |
| 13 | EE2 cannot freely bypass scarcity | Implemented | Effective EMC exclusions cover both pearls and eyes. Native Condenser and Tablet output probes include pre-existing targets and learned items. Native Stronghold loot remains finite. A complete enumeration of other pack sources remains partial. |
| 14 | Save, pack and earlier Survival compatibility | Partially implemented | Native compatibility covers revisions 1–7, old chunks, edited rooms, IC2 and BuildCraft machinery, and the single ZTOAgent. The compatibility matrix also tracks manual input and graphical checks. |
| 15 | Surface preparation through return with pearl | Partially implemented | The normal path supports renewable tank charging, multiple tanks, light, retreat, ordinary or Tekkit weapons and one native reward. A marked Survival save provides the route and equipment for the owner expedition. The continuous human playthrough remains pending. |

## Remaining draft requirements and design decisions

| Draft section | Status | Finding |
| --- | --- | --- |
| 1–2.1, 2.3 and 15, discovery and atmosphere | Partially implemented | Marine strata, dim colonies, exposed masonry and lamps provide local cues. The candidate removes an independent per-cell Observatory lottery while retaining the existing anchors, Trench-depth eligibility and layout validation. In the fixed four-seed survey of 1,444 grid cells, suitable layouts rose from 9 to 15. This is measured suitability across the surveyed world area. Distance from an actual coast, search time and visual recognition remain unmeasured. |
| 2.1, reliable cues recognizable during a surface search | Missing | Native local cues are strongest from underwater. The draft proposes progressive cues without specifying a surface marker. The portal's visual redesign remains open. |
| 2.2 and 11, generation and performance | Implemented | The deterministic provider and bounded surveys preserve native water, bedrock, multi-chunk ownership and existing Anvil data. New site admission still requires untouched owned slices. Simulation and navigation use loaded chunks. |
| 3–4 and 10, preparation and refill | Implemented | Standard armor slots preserve equipment tradeoffs. Four tanks, an IC2 generator and the compressor in the fixture allow multiple dives. A full tank supplies five minutes at 20 TPS. The native straight-water probe measures about 2.01 blocks per 20 ticks with Flippers. An ideal 210-block route plus a 35-block descent costs about four minutes round trip at that measured pace. The estimate excludes wrong turns, combat and stops. A spare tank or a return dive retains useful margin. |
| 3.1, mask and tank efficiency bonus | Explicitly deferred | The draft leaves this open. Current implementation gives visibility and breathing separate roles. |
| 5, materials and reuse | Implemented | Native blocks and recipes allow architectural recovery and reuse. Stable block IDs and metadata also cover the current staircase, slab, pillar, frieze, grate and pedestal set. |
| 6, single guardian species as wilderness fauna and ruin minions | Superseded by subsequent owner decisions | Distinct wild fauna and finite ruin patrols now fill these roles. Historical site entities remain loadable. |
| 7, navigability and retreats | Implemented | The maze has branches and antechambers, ordinary masonry cover and escape back through flooded routes. The draft's suggestion of breathable rest points remains optional. Current routes retain the industrial preparation tradeoff and allow player-built refuges. |
| 8, three-move Custodian proposal | Superseded by subsequent owner decisions | Direct strike, radial pressure and local minion coordination remain, with Riftstep and physical Compression in the approved five-move set. |
| 9, other pack sources | Partially implemented | The native Enderman, Stronghold pool and principal EE2 loops have been inspected. Full third-party and indirect source enumeration remains open. |
| 8.4, 9.3 and 14, global progression | Explicitly deferred | World pearl budget, allocation, lost-pearl recovery and definitive world flags remain owner decisions. The existing per-site identity supports a future progression authority. |
| 13, suggested candidate order | Superseded by subsequent owner decisions | Equipment shipped in alpha.1 and terrain in alpha.2. Subsequent revisions developed the ruins, combat and ecology. |
| 14, release boundaries | Explicitly deferred | Other regions and dimensions, decompression, body temperature, pressure physics, breathable fluids, oxygen networks, additional machines, End mechanics and mission or boss UI remain outside this candidate. |

The follow-up advances the charter's preparation, discovery and readable danger. Local save ownership, native IC2/BuildCraft machinery, native equipment and the existing per-site reward remain separate integration points.

[World generation](../engineering/abyssal-worldgen.md) · [Equipment](survival-051-alpha1.md) · [Furnishings](../engineering/observatory-furnishing.md) · [Combat](../engineering/abyssal-custodian.md) · [Scarcity](../engineering/ender-pearl-scarcity.md)
