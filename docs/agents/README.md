# Coding agent handbook

Start with the [root instructions](../../AGENTS.md), then the [current state](current-state.md), [handoff](handoff.md) and [backlog](../roadmap/backlog.md). The [Project Vision](../../PROJECT_VISION.md) governs design. Current feature contracts and runbooks govern implementation and verification. The [wiki](../wiki/README.md) is derived navigation; resolve discrepancies against the active branch and approved design before changing behavior.

| Task | Current references |
| --- | --- |
| Current state, work queue and documentation upkeep | [Current state](current-state.md), [handoff](handoff.md), [backlog](../roadmap/backlog.md), [active milestone](../roadmap/active-milestone.md), [wiki schema](wiki.md), [documentation policy](documentation-policy.md) |
| Settings, build and deploy | [Configuration](configuration.md), [environment](environment.md), [build provenance](VERSIONING_POLICY.md) |
| Abyssal Trench, biome IDs and legacy chunk generation | [World generation](../engineering/abyssal-worldgen.md), [Abyssal decoration](../engineering/abyssal-decoration.md) |
| Diving equipment and the LV Air Compressor | [Survival 0.5.1-alpha.1](survival-051-alpha1.md) |
| Art and build identity | [Artwork suite and style guides](../../artwork/README.md), [cube renderer](../engineering/distillation-cube-rendering.md), [build watermark](../engineering/build-watermark.md) |
| Selecting checks and managing fixtures | [Test tiers and host launch restriction](testing.md), [Dev Bridge lifecycle](test-automation.md), [workspace hygiene](workspace-hygiene.md) |
| Calendar, world ownership or rendering | [Lunar implementation](lunar-cycle-implementation.md), [lunar specification](lunar-cycle-system.md) |
| Natural encounters and replay | [Current implementation](survival-021-implementation.md), [integration evidence](survival-021-integration.md), [Survival contract](SURVIVAL_SIEGE_SPEC.md) |
| Survival foundations consolidation | [Master plan](survival-foundations-consolidation.md), [finding ledger and journal](survival-foundations-progress.md), [decisions](survival-foundations-decisions.md) |
| Site sieges and fortress warfare | [Survival 0.4 specification](survival-040-spec.md), [alpha.2 implementation and owner walkthrough](survival-040-alpha2.md), [alpha.1 evidence](survival-040-alpha1.md) |
| Biome ecology, forest wildlife and predation | [Legacy biome registry and current prototype](survival-023-implementation.md), [0.2.3 design draft](survival-023-spec.md) |
| Tactical mobs and mob equipment | [Overworld Enderkin](../../README.md#overworld-enderkin), [equipment contract](MOB_EQUIPMENT_BACKPORT_SPEC.md), [Saboteur compatibility](saboteur-industrial.md) |
| Inventory, crafting and Creative | [Compatibility acceptance](compatibility-acceptance.md), [crafting UX](crafting-inventory-ux.md), [Creative backport](../engineering/creative-inventory-backport.md) |
| Machines, rendering and external APIs | [Architecture](architecture.md), [integrations](integrations.md), [distillation](distillation.md), [pack ABI](../reference/tekkit-classic-3.1.2/README.md) |
| Diagnostics protocol | [Dev Bridge](dev-bridge.md) |
| Territorial activity and threat | [Ordinary hostile pressure](survival-021-implementation.md#ordinary-hostile-pressure), [design direction](territorial-threat-design.md), [roadmap](../roadmap/README.md) |
| Provenance, settlements and local protection | [Survival 0.3 design](survival-030-spec.md), [alpha.4 implementation and 0.4 handoff](survival-030-alpha4.md), [alpha.3 baseline](survival-030-implementation.md) |
| Abyssal exploration and the 0.5.1 candidate | [Specification audit](survival-051-spec-audit.md), [equipment](survival-051-alpha1.md), [beta.5 offshore expeditions](survival-051-beta5.md) |

## Historical evidence and reference material

[Alpha.1 assault](survival-assault-acceptance.md), [alpha.2 playtest](survival-assault-alpha2.md), [equipment acceptance](mob-equipment-acceptance.md) and [singleplayer acceptance](singleplayer-acceptance.md) record earlier observations. The alpha.5 [beds and composition](survival-alpha5.md), alpha.6 [outdoor placement](survival-alpha6.md) and alpha.7 tactical guide preserve feature-specific procedures alongside historical results. Open earlier notes when their artifacts, compatibility findings or fixtures matter. Screenshots, past proposals and the pinned API catalog are supporting references. Keep local saves, copied binaries and reports in ignored staging paths.

Report the tested source and artifact, and distinguish portable, build, actual pack and owner evidence.
