# Survival foundations progress

[Master plan](survival-foundations-consolidation.md) · [Decision log](survival-foundations-decisions.md) · [Audit](survival-foundations-audit.md)

## Finding ledger

The audit's baseline classifications and runtime observations carry forward because the audit merge changed only documentation. Reproduction and verification against candidate artifacts are tracked separately.

| Finding | Original severity | Applicability and source concern | Candidate | Resolution, evidence and status |
| --- | --- | --- | --- | --- |
| F01 | High | `AssaultWorldState` wrote an integer in place of unreadable optional data. | C1 | Native old-schema, replay, opaque malformed tag and ordinary assault dirty/save/reopen passed. The future payload was recovered byte-for-byte as an NBT value. VERIFIED. |
| F02 | High | `NaturalSpawnProbe` conflated native overshoot and the boosted bound. | C1 | Pinned probes check pass-entry and boosted insertion contracts, with independently recorded native density and successful insertions. VERIFIED for the matched fixture. |
| F03 | High | `SiteSiegePolicy` limited frequency and `SiteSiege` rejected unresolved footprints for natural admission. | C2–C3 | Consecutive Full Moons admitted the same site under both measured profiles. Natural and manual perimeter admission and unloaded refusal passed for the same clipped factory. Broader incidence remains unknown. PARTIALLY_VERIFIED. |
| F04 | High | `SiteSiege` commits and warns before spawning, and contact is distinct from insertion. | C2 | History records each observed site stage and the empty-deployment outcome. Native pre-insertion warning passed. Defender interpretation and broader empty-warning incidence remain unknown. PARTIALLY_VERIFIED. |
| F05 | High | Local calendar, territory, siege and boat depend on one observer or client input. | C5 | Separate authority and input seams. Dedicated signatures are prior evidence only. OPEN. |
| F06 | Medium | A bounded occupancy ledger saturates quickly and center blending varies spatially. | C3 | Native matched rooms reached 24 raw presence and 24, 12 and 6 blended activity. Wider layouts and calibration remain open. INVESTIGATING. |
| F07 | Medium | Existing tiers depend on biome and return score, and manual escalation bypasses natural reachability. | C2–C4 | Show the environmental input, territorial input and tier margin. Rarity and intensity targets remain provisional. INVESTIGATING. |
| F08 | Medium | Protection reasons were consumed as presentation text. Vault and wide-cover cases remain uncertain. | C3–C5 | Typed protection causes retain existing behavior in the native fixtures. Vault, dock and wider pressure tests remain open. PARTIALLY_VERIFIED. |
| F09 | Medium | Combat depends on the selected part. Persistent survivors can outlive census observations. | C3–C4 | Track arrival, local defender continuity, retreat and repeated survivor load. OPEN. |
| F10 | Medium | Industrial relevance depends on multiple role, route and native commit gates. | C4 | Compare native interference and recovery across single-feed and redundant systems. Natural incidence unknown. OPEN. |
| F11 | Medium | `ThiefTrail` custody spans independently saved player, map and chunk state. | C1–C4 | Clean recovery and the loaded tagged-drop split now conserve the item. Independent rollback of the initial debit still reproduces both duplication and loss. A moved or consumed drop can remain ambiguous. PARTIALLY_VERIFIED. |
| F12 | Medium | Dense `ProvenanceStore` saves and coupled `SiteSiege` concerns. | C5 | Measure distinct workloads before extracting or optimizing. Production incidence unknown. OPEN. |
| F13 | Medium | Deck-local effects and generated machinery have distinct world-query ownership. | C5–C6 | Compare cabin, open deck, dock and refurbished ruins. Cross-system gameplay remains unverified. OPEN. |
| F14 | Medium | `AerialEcology.Snapshot` attributed site support to Lunar. | C1 | Native ordinary wildlife, natural Player Assault and daytime manual Site Siege identify distinct origins. VERIFIED headlessly. |
| F15 | Medium | Provenance, site and history capacity limits and loaded population scans. | C3–C5 | Measure and expose eviction/refusal without ID reuse. Long-world incidence unknown. OPEN. |
| F16 | High | `LunarAerialProbe` terminated before even the first ground window closed. | C1–C2 | Bounded three-wave observation logs reservation, native rejection, first insertion and terminal state. A separate native combat sample reports first damage. VERIFIED for the controlled fixture. Natural encounter frequency remains open in C2. |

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

## 2026-12-04 · C1 candidate b3a3a1b

`build-and-deploy.bat` passed again at `b3a3a1ba336a5447026b47247a03568754969d28`. The untracked owner draft accounted for the build's dirty flag. The published archives and the isolated staged Prism install matched mod SHA-256 `5d272c7c15bf76c32bb68675c3b3f4b4c33e45478eb98b8203bd8a34b7067fd3` and agent SHA-256 `aaa30baa28cdad743fda323902a2ab37546a82eaa7f11877e4f9f5a11dcf8571`. Profile `local-dev` kept the baseline fingerprint. No owner instance was changed.

`test-zto-agent.ps1 -Focus thief` passed clean recovery and the new token check. The newer-chunk case reopened at two inventory items plus one native drop, down from four total before the fix. The newer-map and newer-player cases still yielded four and two respectively. These are known conservation failures even when the probe exits successfully. A future acquisition protocol should use one native commit owner for the debit and receipt. Preserve legacy claims and ordinary native drop pickup semantics. A release recovered from an unloaded or consumed item has separate evidence needs.

`-Focus natural-spawn` yielded 82 quiet versus 134 occupied. The exact-pair full run independently yielded 83 versus 134, with a vanilla cap of 79. Both runs passed the per-pass checks. `-Focus expedition` and `-Focus underwater` passed native integration. Review of the compatibility matrix confirms owner graphical checks remain NOT RUN.

The owner configuration explicitly enables `experimentalEnderkinEncounters`. Fresh defaults disable it. Both enable natural Site Siege. Keep these profiles distinct when collecting the first natural C2 baseline. Existing controlled dusk probes establish placement and admission results in their own fixtures. They do not measure naturally experienced frequency over consecutive days.

The full pinned `test-zto-agent.ps1 -Pack` runner completed with exit 0 on the exact pair above. The Normal lunar fixture recorded four ground deployments by tick 350, eight total, one air slot, 62 native light rejections, first ground insertion at tick 200 and `RESOLVED/ENCOUNTER_TIMEOUT`. The native combat sample observed first defender damage at tick 152. The pre-drop-fix pack run also reached final resolution, with first insertion at tick 300. These are controlled deployment and combat observations. The same candidate also passed `-Focus trench` and `-Focus custodian` for generation, disk restoration, structure and reward behavior.

### C1 checkpoint

F01, F02, F14 and the F16 verification defect are verified in the pinned headless scope. F11 remains open for inventory-versus-custody rollback after the bounded repair. Keep the candidate in review, preserve the two negative conservation observations and exclude any claim of transactional crash safety. An owner review should exercise the three origins in the Debug Hub from marked disposable worlds only. The existing [manual siege checklist](survival-040-alpha2.md) describes the daytime request and cancellation path. Owner visual acceptance is NOT RUN.

The next independent implementation action is the C2 natural baseline, before cadence or balance changes. Use pinned default terrain and the normal scheduler under the two recorded configurations. Capture occupied dusk, recognition, approach, reservation, warning, insertion, first contact and release. Continue F11 acquisition work before release readiness and preserve the existing native pickup contract while investigating.

## 2026-12-04 · C2 measurement opened at 0163461

C1 is under review in [draft PR #66](https://github.com/gabrielezed/ZedsTekkitOverhaul/pull/66). Its documented custody failure remains open. Start C2 on a separate branch with a scripted occupied cabin on native Default terrain. Keep the current scheduler for the baseline, and count only native contiguous boundaries. The script's preparation and observation are controlled inputs. A paired run is evidence for its seed and observer schedule.

The two five-day paired control runs used the C1 artifact and native Default Standard terrain. Both configurations in both worlds recorded five occupied dusks, five recognized dusks and one Full Moon. At seed 32022 the site was eligible. Default settings produced one warning, 14 attempts, six native insertions and seven approach-arrival observations. Owner settings produced one warning, 50 attempts, five insertions and five arrival observations. Both released the force after reinforcements exhausted. The default observer sustained damage and the owner-profile observer sustained none. Damage source was unclassified. At seed 32021 the old rarity gate skipped the site in both profiles. One ordinary assault warning and 336 attempts in each profile produced zero ground insertions and zero aerial slots. These are four controlled natural windows. Role frequency, legibility and the spread across other terrain remain open.

Cadence and developer traces were implemented after collecting the baseline. The portable lunar suite passed. Verify the migration, the existing prior-boundary replay guards and the paired native campaign on the rebuilt artifact before accepting this portion of C2.

## 2026-12-04 · C2 artifact and pinned tactical failure

`build-and-deploy.bat` passed at `e538d466fea0db20182bc455c4bf17f07819963a`. The untracked local owner draft accounts for `sourceDirty=true`. The staged Prism install matched mod SHA-256 `93ee53bd930f9b8c4db08b1e0a87148220904782ea30b645f381c9fa8cb2805a` and agent SHA-256 `031363ba709bb0b6a797d2e91920b5aba17b01478ac44b118776b6aaada03315`. Profile `local-dev` kept the baseline fingerprint and four approved overrides. The owner install was not changed.

The exact-pair `-Pack` attempt passed the native admission, legacy migration, replay, opaque optional record and warning-before-insertion checks. It then failed in the manual `siege-cobble-combat` fixture before Tank windup. The captured snapshot records `OCCUPIED`, 34 Tank occupied rejections, 57 active-cap deferrals, five controlled attackers and zero structural changes. The natural toggle is off in this fixture. Preserve this failure and compare native path and population behavior before retuning the role in C4. The earlier completed C1 suite carries evidence for its own pair. The C2 full-suite result is FAIL.

The [territory audit](survival-foundations-audit.md#d-prioritized-findings) remains consistent with the production thresholds. Baseline environment 12 plus maximum activity 32 reaches 44, below MAXIMUM at 45. Stationary presence 24 plus even swampland 18 reaches 42. The monitor exposes those inputs and the margin for natural classification. Tier tuning remains open pending more representative sites and a rarity target.

The matched post-change campaigns completed on both profiles. At seed 32021 the first Full Moon considered site 1. The final insertion validation declined its approaches, so no Site Siege warning or deployment occurred. The fallback ordinary warning and 336 attempts still yielded zero insertions. At seed 32022 the first Full Moon produced one Site Siege warning and five default-profile or six owner-profile insertions. The trace shows the separation between reservation, warning, first native insertion, first approach and resolution. A 13-day default-profile run reserved the same site at ticks 109000 and 301000 and inserted five actors at each boundary. Independent lunar aerial, biome, thief and Expedition probes passed for their stated scope. The 13-day owner-profile run was still in progress at this checkpoint.

C2 cadence and legacy migration have pinned evidence. C2 remains a draft pending the manual Tank failure, broader frequency evidence and owner readability. C3 exterior-only recognition and typed geometry can be investigated independently of tactical Tank balance. Keep that work in its own branch.

## 2026-12-04 · C3 opened at d880c45

C2 is under review in [draft PR #67](https://github.com/gabrielezed/ZedsTekkitOverhaul/pull/67). Start C3 with the typed Protected Interior result and the paired natural/manual clipping case. Preserve the existing geometry and work budgets during the type conversion. For partial sites, exercise a loaded exterior and an explicit unloaded control before considering the rest of the C3 calibration.

The 13-day C2 owner-profile run subsequently completed with 13 occupied and recognized dusks. Site 1 reserved the same two dusk ticks as the default profile and inserted five actors in each encounter. The full-pack failure recorded above remains part of C2 evidence.

## 2026-12-04 · C3 focused verification

The staged `local-dev` build at `33232d2e2ec2f90e8e9d82f13ab33d76ce0dd2f4` passed MCP compile, reobfuscation and archive verification of 742 entries, including the 25 manifest assets and four private overrides. The isolated Prism test install matched mod SHA-256 `015ce74e9c288bf1216227a3c0d30e1db3b4f189ff8bd598bab684348da88946` and agent SHA-256 `531b232d2c52bbb742affdb77bd114d7a57897f4ddb9f556cbd30423ca4933f9`. The artwork fingerprint stayed `1150645cd0a1ec9841cd9ff76d3be8999962e7efeb36f6f64c0bd9245bf2fb0d`. The untracked owner draft accounts for `sourceDirty=true`.

`-Focus partial` first attempted a dusk already reserved by the same world's unloaded control. The shared boundary correctly suppressed it. Probe revision `c378dd4` uses the next Full Moon and the same built archives. The corrected test passed. Both encounters used exterior coordinate `(98,63,275)` on the same saved 44-part factory. The manual sample observed four native actors and the natural sample stopped after the first native insertion. The unloaded control preserved the site and inserted zero site actors. No missing chunks were retrieved, and neither perimeter force changed an entrance or wall.

`-Focus protection` passed the low roofs, doors, gates, cave, incomplete geometry, read budget and stable spawn selection. With three identical rooms, center, edge and corner each reached 24 raw presence and recognized site 1. Blended values were 24, 12 and 6, giving threat 36, 24 and 18. Measure a moving resident and center/edge/corner factories before selecting a calibration that preserves a smooth pressure field. The initial result confirms a meaningful admission-tier difference, and the ledger is unchanged.

The initial C3 `-Pack` run reached the same consumed-dusk fixture failure. The corrected suite at probe revision `c378dd4` completed with exit 0 on the same staged pair, including the manual Tank case. This provides a current pass; the C2 manual Tank failure remains recorded. The pinned combined lunar fixture recorded eight ground insertions, one air slot, first insertion at tick 220 and 105 native light rejections before final encounter timeout. Independent waterfront, offshore, Custodian, portable lunar, territory and documentation probes passed. F11 still reproduced totals of four and two for the initial acquisition splits and conserved three for the loaded-drop split.

### C3 checkpoint and resumption

The perimeter and typed geometry work is ready for draft review. C3 acceptance remains open. Next, compare equivalent structures with walking and return schedules across cell boundaries and across corroborated parts of one compound. Record occupancy, protection, defender release and registry/census refusal separately before changing coefficients or defender-presence rules. Use the existing dense and clipped fixtures to measure where geometry is unknown. The two acquisition rollback cases remain open. After C3, trace the Tank occupancy failure, industrial repair and long-lived survivors for C4. C5 authority and performance work and C6 owner campaigns remain pending. The release version is still `0.5.1-beta.5`. Graphical and owner acceptance were NOT RUN.
