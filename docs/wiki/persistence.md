# What survives save, reopen and rollback?

- ID: persistence
- Category: system
- Scope: World, chunk, entity, item, sidecar and configuration state across saves and interruptions
- Reviewed: cec9cc1ac3625a791957b18508c0efec2018ccd4
- Implementation: partial
- Evidence: [Foundation progress](../agents/survival-foundations-progress.md) records native reopen, interrupted saves, opaque optional NBT, provenance retry, Custodian revisions, vessel NBT and Thief split-save checks.
- Sources: [Authority boundaries](../engineering/survival-authority.md), [Observatory records](../engineering/sunken-observatory.md), [Expedition Boat](../engineering/expedition-boat.md), [Pearl scarcity](../engineering/ender-pearl-scarcity.md), [Decisions](../agents/survival-foundations-decisions.md), [Configuration](../agents/configuration.md)
- Related: [Exploration](exploration.md) · [Settlements](settlements.md) · [Authority](authority.md)
- Limits: Independent rollback after Thief release or redemption can erase the evidence needed to distinguish a lost drop from a consumed one. Crash after a recorded historical defeat can lose its emitted pearl. Readable state is not a transaction across independent files.
- Open: What recovery protocol should resolve ambiguous rollback without breaking native pickup or modifying existing saves?
- Currency: current

## Explanation

State stays with its native owner where possible. World and calendar watermarks, territorial history and siege reservations use native save data; entities and chunks own boats, vessels, Observatory patrols, Custodian state and wild wildlife. Observatory admission uses a bounded record under `data/zto-observatories/` written atomically before block writes, plus a chunk stamp loaded with the native chunk. Slice and record saves are independent, so interrupted builds may leave a partial site or unavailable encounter and never auto-repair player edits.

Item NBT holds tank oxygen, the Thief token and other ZTO item state. The execution agent transfers the Thief receipt at native local-player replacement so inventory debit and receipt share one player snapshot for the demonstrated acquisition splits; surviving tagged drops stay recognizable inside the loaded recovery area. [Decisions D08 and D11](../agents/survival-foundations-decisions.md) state the limits: a carrier removed while the victim is unavailable leaves a receipt for later recovery, but independently rewinding release and pickup can match either history.

Expedition vessels store hull UUID, pose, bounded cells, engine state, separate Diesel and EU counters, belt, anchor and LV bay progress in native entity NBT. Unknown schema versions keep data readable but inactive. Documented Observatory revisions keep their original readers. Config loading appends new keys to existing files and preserves unknown or opaque optional data. Provenance sidecars batch stream I/O and replace atomically with retry. [Compatibility acceptance](../agents/compatibility-acceptance.md) lists the preservation requirements.
