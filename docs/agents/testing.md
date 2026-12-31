# Validation and definition of done

Select tiers by the change. An integration candidate should cover release regressions in the pinned pack. Report PASS, FAIL and NOT RUN, with the tested source commit and JAR SHA-256. Record developer fixtures and owner observations separately.

| Tier | Scope and commands |
| --- | --- |
| 1 — Fast checks | `zto-tools/test-config.ps1` for migration and settings. `zto-tools/test-lunar-calendar.bat` for continuous cycles, event classification, scheduling, placement policy and role selection. Use `zto-tools/test-agent-docs.ps1` for current links, commands and provenance references; it also runs `zto-tools/check-docs.ps1` for wiki metadata, repository paths and reading-path word budgets. Use the crafting, EMC, Hopper and relevant asset or machine self-tests for those areas. |
| 2 — Build and packaging | `zto-tools/build-and-deploy.bat` runs MCP compilation, reobfuscation and streaming JAR validation. Use `ZTO_PRISM_MODS` to deploy to the isolated staging copy. Check the [provenance sidecar](VERSIONING_POLICY.md). |
| 3 — Targeted pack runtime | `zto-tools/test-config-runtime.ps1` checks actual migration and silent startup. `zto-tools/test-alpha6-runtime.ps1 -Modes assault-recurrence` checks recurring dusk and replay. The alpha.5 probe owns native bed/respawn and armor-transfer coverage. |
| 4 — Release regression | Run the alpha.6 and alpha.8 encounter modes and alpha.7 combat, Pulse and both Creative catalogs. Use the [Dev Bridge lifecycle](test-automation.md) for representative Hopper, crafting and distillation transactions and restart persistence. [Release commands](survival-alpha8.md#configuration-regression) |
| 5 — Stress and visuals | Alpha.7 `stress` and `visual` are targeted runtime probes. Use the [tactical guide](survival-alpha7.md) and [distillation rendering checklist](../engineering/distillation-rendering-and-binding-v2.md) for owner-facing visual review. |

Keep marked saves disposable. Keep output in ignored staging and report paths. Run graphical fixtures serially when timing matters. Verify that the process exits and report unresolved shutdown issues. Compare measurements for the same fixture and artifact when claiming a performance change.

The Saboteur runtime suite covers `exercise`, `restart` and `stress` modes. Both alpha.7 Creative modes check the Saboteur egg alongside the existing eggs. The [Saboteur guide](survival-02-alpha5-saboteur.md) describes the fixture and historical evidence. The Windows launch restriction below applies to all graphical runners.

Use `zto-tools/test-zto-agent.ps1 -Pack` to verify the pinned overlay and direct industrial hooks without a graphical process. It also compares ordinary hostile populations in matched quiet and occupied Tekkit worlds. The [compatibility manifest](compatibility-acceptance.md) tracks live gesture, rendering and throughput checks separately.

Use `-Focus natural-spawn` for native cap operands and matched night samples, `-Focus aerial` for ordinary wildlife, `-Focus lunar-aerial` for combined deployment and contact observations, and `-Focus thief` for clean and mixed-save custody. The mixed-save probe reports inventory and drop conservation independently of the clean recovery checks.

Use `-Focus natural-lunar` for paired five-day Default Overworld observations. `-NaturalLunarSeed` selects native terrain and `-NaturalLunarDays` controls the horizon. Each run compares fresh Survival settings with the installed Tekkit Dev Survival settings in separate disposable saves. The fixture constructs a cabin, leaves the observer stationary and uses native world ticks, spawning and calendar events. Damage from any source is reported separately from site arrivals.

Use `zto-tools/test-zto-agent.ps1 -Focus observatory` for revision-aware native site generation and persistence, flooded routes, protected old chunks, scoped OptiFine ceiling culling, native lighting, and creature damage and combat. Pass `-ObservatoryPreviewDirectory` to select the output folder for graphs, native sections and scene snapshots. [Observatory walkthrough and seeds](survival-051-beta1.md#owner-save)

Use `zto-tools/test-zto-agent.ps1 -Focus custodian` for the focused native Custodian and EE2 scarcity fixture. Add `-CustodianOwnerSave` to export only the marked owner world as a zip. The test deletes its runtime workspace after export. [Custodian walkthrough](../engineering/abyssal-custodian.md)

For 0.2.3-alpha.2, the same headless pack runner checks the native Enderkin substitution sample and population limits, magpie habitat and player-item recovery, and Fugl chicken hunts. `-Focus mining` exercises the restored local Survival controller with a stone pickaxe and both IC2 drills. See the [biome ecology implementation and playtest](survival-023-implementation.md).

Use `zto-tools/test-zto-agent.ps1 -AerialSample -PackJava java` for the repeated ordinary-only aerial sample. `-CandidateJar` selects an archived mod for that sample. The controlled pack suite separately checks failed formations, predator warnings and recovery, lunar allocation, and the magpie scavenging and egg lifecycle.

Use `zto-tools/test-zto-agent.ps1 -Focus cabin` for the suspended cabin regression and `-Focus mutations` for interrupted surveys. Use `-Focus compound`, `-Focus protection` and `-Focus query` for multipart recognition and migration, local geometry, and the read-only contract. `-Focus settlement` runs the complete native recognition suite, and `-Focus provenance` checks block observations and evidence persistence. The full `-Pack` suite includes settlement, protection and provenance. [Pinned results and owner walkthrough](survival-030-alpha4.md)

Use `zto-tools/test-zto-agent.ps1 -Focus industrial` for IC2 1.97 fixtures, successful native GUI dispatch, color and cable limits, site growth and save/reopen. The runner includes the industrial probe in `-Focus settlement` and `-Pack`. Use `-Focus industrial-profile` for new IC2 timing workloads and `-Focus settlement-profile` for the comparison with earlier cabin and dense vanilla geometry measurements. [Industrial acceptance](settlement-industrial-recognition.md)

Use `-Focus modded` for the native mixed factory, unfamiliar fixture, unlogged workshop, long BuildCraft pipe and class-independent controls. The test directly registers actual client classes from the pinned pack in headless worlds. Use `-Focus modded-profile` for generic equipment timings with IC2 enrichment unavailable. The default recognition and full pack suites include the mixed-mod fixture. [Generic acceptance and timings](settlement-generic-modded-evidence.md)

Use `-Focus partial` for the owner-scale clipped factory, continuous growth, save and reopen, temporary walls and unresolved siege approach. To reproduce the blocked decision, use `-Focus partial-baseline -CandidateJar <pre-fix PR 45 jar>`. The default recognition and full pack suites include the partial fixture. [Partial footprint evidence](settlement-partial-footprints.md)

Use `zto-tools/test-zto-agent.ps1 -Focus site-siege-terrain` for illuminated natural and manual approaches, cover, waterfront movement, bridge width and staging, a broken or unloaded bridge, and restoration. To compare the pre-correction deployment, add `-TerrainBaseline -CandidateJar <archived-alpha.2.jar>`. The focused site-siege and full pack suites include the terrain fixture.

Use `zto-tools/test-zto-agent.ps1 -Focus site-siege-completion` for the native manual mailbox, changed entrances, persistent aerial slot, native save and chunk eviction, independent recent histories, and the two-site post-release and reopen profile. It also exercises native deaths after release, unknown disappearances, conflicting identities, the 256-row boundary and manual census collection with major admission disabled. The focused site-siege and full pack suites also exercise those paths. [Completion acceptance](survival-040-acceptance.md)

The native siege suite exercises infantry serialization, save/reopen, cancellation, survivors after the last deployment window, and cargo recovery. The headless chunk fixture queues the native provider after the defender leaves, checks eviction, and reloads the exact infantry count. Automatic graphical eviction remains an owner check. See the [alpha.4 walkthrough](survival-040-alpha4.md) for owner checks.

Use `zto-tools/test-zto-agent.ps1 -Focus site-siege-escalation` for native threat profiles, staged deployment, specialist combat and recovery, constrained geometry and population profiling. Use `-Focus site-siege` for these checks plus native dusk arbitration, daytime calls and cancellations, group movement, doors and gates, bounded structural damage, industrial conservation and save/reopen in the pinned pack. The focused runner exercises the owner-thread command mailbox. Use `-Focus partial` for the clipped factory with verified local exterior geometry. The full `-Pack` suite includes both fixtures. The owner walkthrough covers the physical UI at each legacy GUI scale. [Site Siege evidence and owner walkthrough](survival-040-alpha2.md)

For territory, run `zto-tools/test-territory.ps1` after MCP compilation to use the legacy NBT classes. Run `zto-tools/test-alpha6-runtime.ps1 -Modes territory-legacy,territory-threat,territory-elevated,territory-both` with the reobfuscated JAR in the isolated staging copy. The quiet and elevated modes use authenticated HTTP to compare game-thread observations with Bridge replies. [Territorial evidence](survival-02-alpha2.md#verification)

For concurrent assault pressure, run `zto-tools/test-alpha6-runtime.ps1 -Modes composition-disabled,composition-quiet,composition-ordinary,composition-elevated,composition-quantum`. These modes retain hostiles and compare the planned slots and actual insertions over authenticated HTTP. For Hard entrances use `composition-hard,composition-hard-iron,composition-hard-powered,composition-hard-retreat`. Use `composition-hard-open,composition-hard-balanced` to compare production and a fixture-only 50:50 mix. Use `-Modes composition-hard-baseline-open -CandidateJar <alpha.3 JAR>` for the historical all-skeleton comparator in a disposable instance. For selected-versus-inserted roles use `composition-quiet-enderkin,composition-ordinary-enderkin,composition-elevated-enderkin`. The staged role fixture remains available as `composition-both`. [Balance and evidence](survival-02-alpha4.md)

Run `zto-tools/test-zto-agent.ps1 -Focus expedition` for the native moving deck, local construction, propulsion, Diesel and LV accounting, inventories and storage. Use `-ExpeditionOwnerSave` to retain the marked owner fixture as a ZIP. [Offshore walkthrough](survival-051-beta5.md)

## Background client launch

The shared Windows launcher returns `INPUT_ISOLATION_UNVERIFIED` before any client, copy or live profile mutation. The retired Win32 desktop launcher only verified window placement. The legacy client can grab and recenter the mouse, and the installed LWJGL build has native cursor clipping and an AWT-parent exception to its foreground check.

Use the portable test tiers on the host. For a graphical pack test, use a separate VM with its own OS input session, an isolated Tekkit Dev profile, and host input integration disengaged. The host runners remain blocked and require a guest-specific launch integration before unattended graphical use. Run an interactive host test only at the owner's request.

The read-only [Windows input sampler](../../zto-tools/runtime-tests/BackgroundMinecraft.cs) records the input and thread desktops, foreground, focus and capture PIDs, cursor position and clip rectangle from the interactive session. Use it alongside process identity and exit checks when validating a replacement, including startup, normal exit, crash, timeout and force-stop cases. Keep test processes away from the host session while gathering evidence. See [workspace hygiene](workspace-hygiene.md) for fixture lifetime and evidence.

## Silent client launch

The installed Minecraft 1.2.5 client reads `music:0.0` and `sound:0.0` from its own `options.txt` before initializing SoundManager. The shared [preparation helper](../../zto-tools/runtime-tests/SilentMinecraft.ps1) writes both values before launch and can create a missing options file. It is used by all tracked automated graphical launch paths.

- The alpha.5, alpha.6, alpha.7 and config runners only mute per-run copies. Their clients assert both effective volumes are zero and the SoundSystem backend is absent. The configuration probe also calls music and sound playback before checking the backend again.
- The Prism lifecycle runner mutes only the isolated Tekkit Dev instance while it owns the launch. It restores the exact original options after exit. If forced termination prevents cleanup, close the client and use `zto-options-before-automation.bak` in the Tekkit Dev game directory to restore the original `options.txt`. Never run the lifecycle with an ordinary profile.
- Use a manual launch in a separate disposable profile for owner-requested sound design checks. Leave host-wide audio controls alone.

For historical release evidence use the [handbook index](README.md#historical-evidence-and-reference-material). For the current source and ownership map see [current implementation](current-state.md).

## C5 integration notes

[Survival world authority and dedicated migration](../engineering/survival-authority.md) describes the active ownership boundaries and the pinned client ABI that still needs a dedicated counterpart. The calendar and territorial ledger retain their historical layouts. Run `test-zto-agent.ps1 -Focus authority` for repeated native bind, pause, dimension transition, save switching and reopen. It also checks two distinct observation cursors against one active territorial clock. The test exercises a local native world.

Use `-ArtifactDirectory` to select an archived mod and ZTOAgent pair without changing the published local artifacts. Use `-Focus aerial-profile` for the synthetic loaded-list scan and `-Focus settlement-profile` for distinct dirty/clean storage workloads. Use `-Focus expedition` and `-Focus observatory` for ship shelter, coastal occupancy and ruin reuse.
