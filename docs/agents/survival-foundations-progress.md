# Survival foundations progress

[Master plan](survival-foundations-consolidation.md) · [Decision log](survival-foundations-decisions.md) · [Audit](survival-foundations-audit.md)

## Finding ledger

The audit's baseline classifications and runtime observations carry forward because the audit merge changed only documentation. Reproduction and verification against candidate artifacts are tracked separately.

| Finding | Original severity | Applicability and source concern | Candidate | Resolution, evidence and status |
| --- | --- | --- | --- | --- |
| F01 | High | `AssaultWorldState` writes an integer in place of unreadable optional data. | C1 | Preserve the opaque tag and keep siege admission closed. Baseline source and audit reproduction. INVESTIGATING. |
| F02 | High | `NaturalSpawnProbe` confounds native overshoot and the boosted bound. | C1 | Assert guard operands and matching insertion deltas. Audit reproduced 91 vs 134. INVESTIGATING. |
| F03 | High | `SiteSiegePolicy` limits frequency and `SiteSiege` rejects unresolved footprints for natural admission. | C2–C3 | Capture baseline and verify cadence and conservative frontage independently. Natural incidence unknown. OPEN. |
| F04 | High | `SiteSiege` commits and warns before spawning, and contact is distinct from insertion. | C2 | Trace the lifecycle through resolution. Empty warning incidence unknown. OPEN. |
| F05 | High | Local calendar, territory, siege and boat depend on one observer or client input. | C5 | Separate authority and input seams. Dedicated signatures are prior evidence only. OPEN. |
| F06 | Medium | A bounded occupancy ledger saturates quickly and center blending varies spatially. | C3 | Compare identical structures under matched occupation. Field magnitude unknown. OPEN. |
| F07 | Medium | Existing tiers depend on biome and return score, and manual escalation bypasses natural reachability. | C2–C4 | Record real tier margins and contact before tuning. OPEN. |
| F08 | Medium | Protection reasons are consumed as presentation text. Vault and wide-cover cases remain uncertain. | C3–C5 | Use typed causes and compare representative structures. OPEN. |
| F09 | Medium | Combat depends on the selected part. Persistent survivors can outlive census observations. | C3–C4 | Track arrival, local defender continuity, retreat and repeated survivor load. OPEN. |
| F10 | Medium | Industrial relevance depends on multiple role, route and native commit gates. | C4 | Compare native interference and recovery across single-feed and redundant systems. Natural incidence unknown. OPEN. |
| F11 | Medium | `ThiefTrail` custody spans independently saved player, map and chunk state. | C1–C4 | Reproduce mixed-save outcomes before reconciling by claim token. Audit verified clean recovery only. INVESTIGATING. |
| F12 | Medium | Dense `ProvenanceStore` saves and coupled `SiteSiege` concerns. | C5 | Measure distinct workloads before extracting or optimizing. Production incidence unknown. OPEN. |
| F13 | Medium | Deck-local effects and generated machinery have distinct world-query ownership. | C5–C6 | Compare cabin, open deck, dock and refurbished ruins. Cross-system gameplay remains unverified. OPEN. |
| F14 | Medium | `AerialEcology.Snapshot` attributes site support to Lunar. | C1 | Attribute from the existing admission origin. Baseline source checked. INVESTIGATING. |
| F15 | Medium | Provenance, site and history capacity limits and loaded population scans. | C3–C5 | Measure and expose eviction/refusal without ID reuse. Long-world incidence unknown. OPEN. |
| F16 | High | `LunarAerialProbe` terminates before even the first ground window closes. | C1–C2 | Observe complete deployment and report early contact and native rejection independently. Audit reproduced 104 light rejections before tick 350. INVESTIGATING. |

## 2026-12-04 · C1 opened at f14bd44

Branch `codex/survival-foundations-c1` starts at the merged audit. The pre-existing untracked `survival-051-specs.md` remains local. The installed mod and built pair were captured under ignored `dist-zto/artifact-backups/survival-foundations-baseline-f14bd44`, alongside sidecars, recovery archives and artwork evidence. The baseline mod digest is `6b937e007deab971a1003ec2f7f1623b1b9ca4f7c6eaa25a77a07aaacc401ee6`, the built agent digest is `664c3c281bb3252feeb9f19bdb3144dda4fd6b059a50b6965be71992096ab954`. Baseline profile `local-dev` has fingerprint `1150645cd0a1ec9841cd9ff76d3be8999962e7efeb36f6f64c0bd9245bf2fb0d`.

Next action is to correct F01 and F14 at their serialization and snapshot owners, then revise F02 and F16 in the existing pinned probes. Follow with F11 mixed-save evidence and the full pinned runtime suite. C1 is open. Owner graphical acceptance is NOT RUN.

## 2026-12-04 · C1 first implementation

`AssaultWorldState` preserves unreadable optional tags as opaque copies. `AerialEcology` attributes the active group to its existing origin. The native probes now exercise future payload save/reopen, the three aerial origins, pass-by-pass spawn guards and the full combined assault window. These changes are implemented pending build and runtime evidence. Begin the staged local-dev build while preparing the interrupted thief custody fixture.

## 2026-12-04 · C1 mixed saves and first pinned run

The staged dirty build at `f14bd44` passed MCP compile, reobfuscation and archive verification. It packaged 25 manifest assets, including four private overrides. The tested mod was `87681e339f68f9e8bd5097da5da981ab1f3c2a55b00c9548627f30b23d27c83d`, agent `948df60296e1f01dce72d2d25f4f297c887c2259e09fe8edd6c893cf25ee97d0`. Artwork fingerprint matches the baseline. Tekkit Dev's installed pair is still the baseline.

The first pack attempt exposed RetroGuard's erased signatures in new probe code. The corrected probe compile and initial pack run reached native future-NBT preservation, site origin, normal thief reload and the quiet/occupied cap checks (80 against 134, vanilla entry cap 79). The run then failed because the ordinary flock fixture still asserted the former origin label. The fixture now checks the new label. The compile failure and failed run are retained in separate ignored logs. Calendar, territory, configuration and documentation portable checks passed.

The focused thief probe reproduced three failures from three identical starting items. A newer map and stale player snapshot yielded four after recovery. A newer player and missing claim yielded two. A newer saved native drop and stale live claim yielded four. The fixture uses native player NBT snapshots, native MapStorage and native chunk save and reload. It leaves the original resource and metadata intact in the clean case. No real player save was involved.

The narrow F11 patch records the existing token in native loose-item metadata and looks for it in the bounded release area. This addresses a loaded surviving drop only. A receipt stored solely in the player ForgeData would disappear across the pinned native respawn path, which recreates the player and copies selected vanilla fields. A receipt must survive normal respawn and distinguish an uncommitted debit from an already consumed release before it can safely reconcile the remaining two splits. Next action is to verify the tagged-drop repair and keep unresolved conservation defects visible in C1 acceptance.
