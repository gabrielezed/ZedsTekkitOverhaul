# What is proven, and what remains open?

- ID: evidence
- Category: review
- Scope: Evidence levels, test tiers, artifact identity and owner acceptance
- Reviewed: cec9cc1ac3625a791957b18508c0efec2018ccd4
- Implementation: partial
- Evidence: [Foundation progress](../agents/survival-foundations-progress.md) records exact artifact hashes, paired builds, native probes, timing samples and the C6 handoff. [Compatibility acceptance](../agents/compatibility-acceptance.md) lists source, hook and behavior evidence per mandatory feature.
- Sources: [Testing](../agents/testing.md), [Versioning policy](../agents/VERSIONING_POLICY.md), [Environment](../agents/environment.md), [Current state](../agents/current-state.md)
- Related: [Authority](authority.md) · [Direction](direction.md) · [Exploration](exploration.md)
- Limits: Headless probes cannot establish subjective balance, visual readability or physical input. The host graphical launcher is blocked; interactive runs belong to the owner or a separate VM session.
- Open: Which blind owner campaigns and interactive visual checks will close C6 and support the 0.5.1 release decision?
- Currency: current

## Explanation

Claims use three compatibility levels: `SOURCE_PRESENT` for implemented code or hook, `HOOK_ACTIVE` for the applied transformation and callback, and `BEHAVIOR_VERIFIED` for observed gameplay. Most release evidence is headless or native pack behavior. Owner visual acceptance and dedicated gameplay remain separate and are reported as NOT RUN until observed.

Validation has five tiers: fast settings, lunar and documentation checks; MCP compilation, reobfuscation and archive validation; targeted native pack probes; release-regression probes; and stress or visual reviews. Reports name the tested commit, JAR SHA-256 pair, artwork profile and fingerprint. The `local-dev` profile includes approved private overrides; public redistribution uses the `public` profile. Build provenance sidecars and archived artifact pairs preserve identity.

The C1–C5 consolidation passed its technical gates at `cec9cc1`, with the latest packaged pair recorded in the [progress journal](../agents/survival-foundations-progress.md). C6 remains: blind owner campaigns for warning, contact, defense, retreat and recovery; field balance across matched histories; interactive graphical and input checks; and the owner release decision. Known limits stay visible: independent Thief rollback ambiguity, non-transactional crash edges, bounded provenance and site capacities, unmeasured long-world incidence, and no dedicated server process. A later documentation commit does not upgrade the tested source or artifact.
