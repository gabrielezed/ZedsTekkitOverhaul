# How does the game recognize and protect a settlement?

- ID: settlements
- Category: system
- Scope: Provenance, occupancy, site identity, partial footprints and protected interiors
- Reviewed: cec9cc1ac3625a791957b18508c0efec2018ccd4
- Implementation: implemented
- Evidence: [Foundation progress](../agents/survival-foundations-progress.md) records matched rooms, center/edge/corner occupation, multipart continuity, partial footprints, capacity limits and native interior checks. High transparent cover and long-world incidence remain limited.
- Sources: [0.3 specification](../agents/survival-030-spec.md), [0.3 handoff](../agents/survival-030-alpha4.md), [Partial footprints](../agents/settlement-partial-footprints.md), [Generic modded evidence](../agents/settlement-generic-modded-evidence.md), [Industrial recognition](../agents/settlement-industrial-recognition.md), [Decisions](../agents/survival-foundations-decisions.md)
- Related: [Survival](survival.md) · [Persistence](persistence.md) · [Encounters](encounters.md)
- Limits: Extremely high transparent roofs exceed the bounded scan. Old worlds have incomplete provenance. Site registry, provenance, territory and census capacities are fixed and distinct.
- Open: How often do typical long-running owner worlds reach registry and provenance limits, and should defaults change in response?
- Currency: current

## Explanation

Recognition has no required base marker. It combines observed block placement and removal, construction corroboration, successful local device use, IC2 wiring evidence and corroborated parts, then retains a site ID from earlier saves. Native modded capabilities let unfamiliar construction and equipment count without hardcoding one factory shape. Construction still defines the site envelope.

A clipped or partly generated structure may receive an ID with partial coverage. Later directly overlapping observations can extend that identity, including a large factory moving within its frontage. A separate survey keeps independent outposts apart while linking buildings across a short courtyard. Unknown geometry and foreign construction remain conservative; no missing chunk is loaded to complete a survey.

Protected Interior is a local geometry assessment, not the same thing as site identity. It reports typed outcomes for roofs, enclosure, openings and routes to exposed ground, keeping unknown overhead visible to callers. Site admission for sieges uses the verified exterior only, because trusting an unresolved footprint could authorize spawning or damage inside a protected room. Existing identities remain authoritative where full-footprint validation is unavailable.

Limits are deliberate: 1,024 provenance sections, 256 persistent site IDs without recycling, 512 territory records and 256 recent census rows. Eviction designates different kinds of evidence and never erases a site identifier. See [decision D10, D13 and D14](../agents/survival-foundations-decisions.md) and [C5 capacity measurements](../agents/survival-foundations-progress.md).
