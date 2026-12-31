# How can world generation add a region without rewriting existing worlds?

- ID: worldgen
- Category: system
- Scope: Abyssal Trench terrain, Observatory placement, decoration, native IDs and disk boundaries
- Reviewed: cec9cc1ac3625a791957b18508c0efec2018ccd4
- Implementation: implemented
- Evidence: [Trench evidence and continuity checks](../engineering/abyssal-worldgen.md) cover seeded native terrain, the provider path, disk restoration and edge seam repair. [C1–C5 progress](../agents/survival-foundations-progress.md) records repeated Trench and Observatory probes on packaged artifacts.
- Sources: [World generation](../engineering/abyssal-worldgen.md), [Decoration](../engineering/abyssal-decoration.md), [Observatory](../engineering/sunken-observatory.md), [Authority boundaries](../engineering/survival-authority.md)
- Related: [Exploration](exploration.md) · [Persistence](persistence.md) · [Authority](authority.md)
- Limits: Existing and previously saved chunks keep their original geometry, including earlier revision seams. Only the pinned Default Overworld provider is supported. New boundaries and future dedicated load paths need separate checks.
- Open: How will a future dedicated provider and save queue preserve integer block IDs and the disk-load bypass?
- Currency: current

## Explanation

`biome.abyssalTrench` defaults to ID 40 within the legacy byte-backed range and is validated against occupied slots at startup. The Trench exists only in new chunks from the pinned Default Overworld surface provider, and only where native ocean masks, surface checks and a deterministic continuous field allow cuts. Land, rivers, beaches and mushroom shores stay untouched. Cuts only lower the native floor, preserve vanilla water at Y62, use deterministic seed fields and respect a bounded halo. Old worlds and disk-loaded chunks bypass the provider completely.

Writes use native integer block IDs and metadata in the forge section path and the existing disk-load contract. Geological coatings, fossils, kelp forests, reefs, anemones, sponges and other decoration occupy source water or verified support only, respecting a one-cell marine edge inset. The provider hook verifies hashes before installing; an unsupported provider leaves native generation active and reports a diagnostic. The same pinned hook family stamps Observatory slices before Anvil queues them.

The Sunken Observatory reserves an anchor in a deterministic grid, surveys the footprint without requesting chunks, and rejects occupied or foreign slices. Each admitted slice owns an independent intersection of a frozen plan; existing blocks and player edits are never repaired or overwritten. Older revisions remain readable under their original geometry and population rules. [The world-generation contract](../engineering/abyssal-worldgen.md) and [Observatory records](../engineering/sunken-observatory.md) are the source contracts.
