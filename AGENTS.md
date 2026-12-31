# Instructions for coding agents

## Read first

1. [Current state](docs/agents/current-state.md): what works, what is partial and what is unverified.
2. [Handoff](docs/agents/handoff.md): work in flight and the next steps.
3. The assigned rows in the [backlog](docs/roadmap/backlog.md), the [active milestone](docs/roadmap/active-milestone.md) and [Project Vision](PROJECT_VISION.md) before designing or implementing a feature.
4. Only the contracts your task needs from the [handbook](docs/agents/README.md). The [wiki](docs/wiki/README.md) is derived synthesis: follow Sources for intent and Evidence for observations.

Distinguish approved design, proposals and observed implementation. Explain how a feature supports the vision and preserves future integration points.

## Compatibility and ownership

- Runtime is Tekkit Classic **3.1.2**, Minecraft **1.2.5**, Forge **3.3.8.164** and FML **2.2.106.176**. Development uses MCP **6.2**, Forge **3.4.9.171**, JDK **8**, Eclipse and FoxyRetroMDK **1.3.6**. Use legacy APIs and verify uncertain calls in the [matching pack artifacts](docs/reference/tekkit-classic-3.1.2/README.md).
- Original mod sources live under `src/minecraft/zed/`. Keep the mod entry point as bootstrap. Never commit or overwrite vanilla or Forge sources, external mod JARs, decompilations, reobfuscated game classes, saves or local configs. Isolate and verify unavoidable core hooks. Protect NEI's patched `gb.class`.
- Read the [environment guide](docs/agents/environment.md) before using production mod libraries in MCP. Preserve EE2/IC2 behavior, numeric IDs, recipes, EMC and NBT unless the task changes them. Document migrations.
- Present machine controls, status, units, capacity and actionable failures in the GUI. Preserve bucket transfers and held-block placement. Keep processing separate from presentation and respect the client/server boundary. Reserve logs for diagnostics.
- Keep Abyssal Trench terrain generation in the pinned provider hook and preserve the disk-load path. Use native integer IDs for Forge section writes. See the [world-generation contract](docs/engineering/abyssal-worldgen.md).
- Keep lunar authority independent of client classes. Gameplay consumes snapshots and event causes. Keep scheduling, placement and diagnostics separate. PLAYER_ASSAULT has no settlement ownership.
- Read the [Dev Bridge guide](docs/agents/dev-bridge.md) before extending the protocol. Keep reads bounded and allowlisted, run them on the owning thread and keep credentials out of Git and logs.
- Preserve established behavior and its activation when changing packaging or tests. Use the single ZTOAgent for justified, version-pinned compatibility hooks. Check the [feature-preservation matrix](docs/agents/compatibility-acceptance.md) and treat a missing mandatory feature or behavioral check as a merge blocker.
- When checking how a Tekkit Classic mod works, consult `tekkit-mods-decompiles/` first. This directory lives beside `AGENTS.md` at the repository root and is kept local, outside GitHub.
- Before creating or editing textures, consult the [artwork suite and style guides](artwork/README.md). Edit the owned source PNGs, then export and validate the runtime copies against the artwork manifest.
- Owner-approved local artwork can differ from the tracked public sources. Use the default [`local-dev` profile](artwork/README.md#build-profiles) for owner playtests. Keep private derivatives in the ignored, hash-keyed overlay and select `public` explicitly for distribution. Preserve approved overrides across features, branch changes and exports. Limit generators to their owned outputs and verify the actual packaged PNGs and profile fingerprint.

## Keeping the documentation useful

Documentation is context for the next agent; stale text is worse than none. Update [current state](docs/agents/current-state.md) and [handoff](docs/agents/handoff.md) by replacing rows, not by appending paragraphs; Git and the CHANGELOG keep history. Follow the [documentation policy](docs/agents/documentation-policy.md) and [wiki schema](docs/agents/wiki.md). Record derived explanations in the [wiki](docs/wiki/README.md) and its [log](docs/wiki/log.md), and keep backlog status in the [backlog](docs/roadmap/backlog.md). Name only paths that exist. Run `zto-tools/check-docs.ps1` after documentation changes; it checks wiki metadata, repository links, backticked paths and reading-path word budgets.

## Workflow

1. Check the branch, working tree and relevant source. When recovering a regression, preserve the installed and built artifacts, sidecars, recovery JARs and artwork evidence before building, switching branches or exporting anything. Keep edits focused and separate migrations from behavior changes where practical.
2. Use the [test tiers](docs/agents/testing.md). Run MCP compilation and reobfuscation before packaging with `zto-tools/build-and-deploy.bat`. Use isolated Tekkit Dev and marked disposable saves for runtime evidence.
3. **Keep the owner's desktop, keyboard and mouse available.** Automated graphical clients are blocked on the Windows host. See [background client launch](docs/agents/testing.md#background-client-launch) for VM testing and [silent launch](docs/agents/testing.md#silent-client-launch) for per-fixture audio. Reserve interactive host launches for owner-requested manual playtests.
4. Review the diff and report what actually ran. Report the artwork profile and installed hash. Compilation checks the code, archive validation checks the selected artwork, and headless runtime tests check behavior without a graphical client. Record in-game visual acceptance separately. Add a focused runtime test for new gameplay where the isolated client can exercise it.
5. Write all repository content and commit/PR text in English. Communicate with the owner in Italian unless requested otherwise. Use focused commits and keep local/generated work out of Git.

Runtime runners own their disposable copies through shutdown and cleanup. Keep compact evidence and require explicit retention for complete fixtures. Use the [artifact retention procedure](docs/agents/workspace-hygiene.md) when adding tooling or cleaning old runs.
