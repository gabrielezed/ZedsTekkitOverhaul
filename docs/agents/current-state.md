# Current state

Release `0.5.1-beta.5` (`BuildVersion.VERSION`). Tickets: [backlog](../roadmap/backlog.md). Work in flight: [handoff](handoff.md). Derived overview: [wiki](../wiki/README.md). Settings: `minecraft/config/ZedsTekkitOverhaul.cfg` ([configuration](configuration.md)). Module owners: [architecture](architecture.md#module-ownership).

| Area | Status | Boundary |
| --- | --- | --- |
| Runtime and target | Implemented | Minecraft 1.2.5, Tekkit Classic 3.1.2, Java 8. Runtime Forge 3.3.8.164 and FML 2.2.106.176; development MCP 6.2 and Forge 3.4.9.171. One version-pinned ZTOAgent. [Environment](environment.md) |
| Lunar cycle and survival loop | Implemented | Eight-day calendar, full-moon assaults, patrols, natural site opportunities, pause and rewind guards. [Lunar implementation](lunar-cycle-implementation.md) |
| Territorial activity and threat | Implemented | Bounded local activity, returns, decay, biome-aware threat and ordinary hostile cap adjustment. [0.2.1 implementation](survival-021-implementation.md) |
| Settlement recognition and protection | Implemented | Provenance, construction and device evidence, persistent site IDs, partial footprints, typed Protected Interior. [0.3 handoff](survival-030-alpha4.md) |
| Site sieges and tactical AI | Implemented | Exterior admission, objectives, bounded breaching, industrial targets, aerial slots and persistent survivors. Natural frequency and owner acceptance remain open. [0.4 alpha.2](survival-040-alpha2.md) |
| Enderkin and wildlife | Implemented | Skirmisher, Breacher, Tank, Thief and Saboteur; mob equipment; Fugl, Skelebird and Magpie. [Ecology](survival-023-implementation.md) |
| Survival 0.5.1 exploration | Candidate | Abyssal Trench, diving gear, Air Compressor, Motorboat, Expedition Boat, Observatory revisions 1–9, aquatic ecology, Custodian and pearl rules. Owner campaign remains pending. [Specification audit](survival-051-spec-audit.md) |
| Industry and prototypes | Partial | Directional Hopper, fractional distillation, Foundry prototype, EMC profiles, Alchemical Converter, Creative inventory, crafting and drag gestures. Prototype disposition remains under review. [Integrations](integrations.md) |
| Persistence and configuration | Partial | Native world, chunk and item ownership; atomic Observatory records and chunk stamps; vessel NBT; config migration. Thief rollback and crash-edge limits remain documented. [Decisions](survival-foundations-decisions.md) |
| Diagnostics and testing | Implemented | Debug Hub, Dev Bridge, headless pack probes, disposable fixtures and artifact provenance. Host graphical launch is blocked. [Testing](testing.md) |
| Dedicated multiplayer | Not implemented | Local authority seams are prepared and server ABI inspected; no server artifact or multiplayer playtest exists. [Authority](../engineering/survival-authority.md) |

Run `zto-tools/test-config.ps1` and `zto-tools/test-lunar-calendar.bat` for fast settings and lunar checks. Run `zto-tools/check-docs.ps1` after documentation changes. Use `zto-tools/build-and-deploy.bat` for compilation, reobfuscation and packaging; select focused probes from the [test map](testing.md). See the [compatibility evidence](compatibility-acceptance.md) for live behavior and the [owner checklist](survival-021-integration.md#owner-verification) for graphical follow-up.
