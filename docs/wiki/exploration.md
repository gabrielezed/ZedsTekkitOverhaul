# What does a Survival 0.5.1 Abyssal expedition require and contain?

- ID: exploration
- Category: product
- Scope: Abyssal Trench, diving equipment, Air Compressor, vessels, Observatory, ecology, Custodian and pearl scarcity
- Reviewed: cec9cc1ac3625a791957b18508c0efec2018ccd4
- Implementation: partial
- Evidence: [Specification audit](../agents/survival-051-spec-audit.md) records the earlier 15-point review; [C1–C5 progress](../agents/survival-foundations-progress.md) records later native checks for Trench, Observatory, Custodian, expedition and scarcity. The continuous owner campaign remains NOT RUN.
- Sources: [World generation](../engineering/abyssal-worldgen.md), [Diving equipment](../agents/survival-051-alpha1.md), [Observatory](../engineering/sunken-observatory.md), [Ecology](../engineering/abyssal-ecology.md), [Custodian](../engineering/abyssal-custodian.md), [Pearl scarcity](../engineering/ender-pearl-scarcity.md), [Expedition Boat](../engineering/expedition-boat.md)
- Related: [World generation](worldgen.md) · [Encounters](encounters.md) · [Persistence](persistence.md)
- Limits: Surface discovery cues, a world-wide pearl budget, full third-party loot enumeration and graphical/owner acceptance remain open. The catalog of decorative blocks and architecture is larger than the original five-block draft.
- Open: What reserve of Ender Pearls and what surface cues make a real expedition findable without turning lost pearls into an unwinnable world?
- Currency: current

## Explanation

The Abyssal Trench is a deepwater region generated in eligible new Default Overworld ocean chunks. The [Underwater Mask, Oxygen Tank and Flippers](../agents/survival-051-alpha1.md) occupy native helmet, chest and boot slots. The mask changes native underwater fog and lightmap without granting oxygen. The tank stores 6,000 ticks of air in item NBT, around five minutes, and is refilled for 1,500 EU at the IC2 Air Compressor. Flippers add 25% native water thrust and no land or collision bypass. The Motorboat covers quick travel; the Expedition Boat adds a walkable deck, Diesel propulsion, an alternator, a BatBox and an LV utility bay that can run the compressor or seven native IC2 machines.

The [Sunken Observatory](../engineering/sunken-observatory.md) is a deterministic multi-chunk ruin with frozen historical revisions. Revision nine keeps the room graph, flooded routes, staged patrols and furniture, and adds a terminal sanctuary with a chest of two or three Ender Pearls. Revisions one through eight retain their layout and single Custodian pearl. Wild Fangfish, Diver Zombies and Diver Skeletons inhabit the Trench and ruin approaches; resonance can direct local Enderkin allies.

The [Custodian](../engineering/abyssal-custodian.md) is a persistent miniboss with telegraphed, readable abilities, bounded pursuit and no infinite healing or minions. Ordinary Endermen no longer drop pearls after the native Looting roll, and EE2 excludes Ender Pearl and Eye of Ender from production. Treasure belongs to a site's immutable identity; loss, destruction and recovery follow native item and world behavior. [Pearl scarcity](../engineering/ender-pearl-scarcity.md) records the exact paths and the remaining policy question.
