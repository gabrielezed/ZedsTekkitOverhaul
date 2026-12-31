# What runs on the local client, and what still blocks multiplayer?

- ID: authority
- Category: system
- Scope: Singleplayer authority seams, pinned client hooks and dedicated server prerequisites
- Reviewed: cec9cc1ac3625a791957b18508c0efec2018ccd4
- Implementation: partial
- Evidence: [C5 progress](../agents/survival-foundations-progress.md) records repeated world binding, pause, dimension transition, save switching, independent observers, helm intent and dense storage workloads. Dedicated ABI inspection found matching server signatures; no dedicated server was launched.
- Sources: [Authority contract](../engineering/survival-authority.md), [Compatibility acceptance](../agents/compatibility-acceptance.md), [Environment](../agents/environment.md), [Versioning policy](../agents/VERSIONING_POLICY.md)
- Related: [Persistence](persistence.md) · [World generation](worldgen.md) · [Evidence](evidence.md)
- Limits: ABI inspection is not a server implementation or gameplay proof. Native hooks are tied to pinned client fingerprints and have no activation fallback on unsupported targets.
- Open: Which of simultaneous attacks, shared settlements, group rewards, offline defense and boat access must be decided before a dedicated bootstrap?
- Currency: current

## Explanation

The supported target is singleplayer Tekkit Classic 3.1.2 with Forge 3.3.8.164, FML 2.2.106.176 and Java 8; development compiles against MCP 6.2 and Forge 3.4.9.171 under JDK 8. One version-pinned ZTOAgent installs only the verified transformations and otherwise leaves native behavior active. Core logic adapts a single native world session and calendar; presentation and input stay client-side. The [authority contract](../engineering/survival-authority.md) maps each owner: calendar, territory, provenance, recognition, sieges, Thief, vessels, wildlife, Observatory and UI/tooling.

C5 separated world advancement, observer sampling, decisions, helm input and presentation enough for singleplayer durability and profiling. A single observer was removed from the core path; paused worlds, rewind watermarks, dimension changes, active site defenders and native chunk ownership keep their boundaries. Provenance I/O remains streamed and atomic.

A dedicated server still needs a separate bootstrap and artifact against the real server ABI, server-owned player and tick lifecycle, entity registration and tracking, server-side container and transfer transactions, authoritative reward and casualty handling, save ordering, and a multi-client campaign. The Thief needs a server-safe receipt and loaded/unloaded reconciliation. World-owned product policies for simultaneous attacks, shared settlements, shared rewards, offline defense and vessel access remain owner decisions. The client-only visual and input hooks stay separate from server authority.
