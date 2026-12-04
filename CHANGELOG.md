# ZedsTekkitOverhaul changelog

## Unreleased

- Preserve unreadable optional Site Siege data through ordinary assault saves and keep the shared consumed boundary.
- Attribute ordinary wildlife, Player Assault and Site Siege aerial encounters to their respective origins.
- Identify a still-loaded Thief drop by claim token when the native chunk is newer than the trail save.
- Offer a natural Site Siege opportunity every Full Moon and let the same site qualify on the next cycle. Preserve the shared dusk watermark and migrate historical site cooldowns.
- Show siege eligibility, warning, native deployment, arrival and resolution in developer diagnostics.
- Allow a recognized partial settlement to receive natural siege pressure from a verified local exterior. Keep its unresolved footprint ineligible for breach objectives.

## 0.5.1-beta.5 — Offshore Expeditions

- Added the Expedition Boat, a walkable hull with a bounded construction deck and single-chest storage.
- Added a physical helm, Diesel propulsion, anchoring and optional belt-driven LV power for a BatBox and an Air Compressor.
- Opened the utility bay to seven compatible native IC2 LV machines. Updated the onboard panels, repeated the hull wood at block scale and rendered all five expedition items as miniature world models.
- Oxygen Tank and Air Compressor readouts now show seconds. The Oxygen Tank icon uses the native item charge overlay.

## 0.5.1-beta.4 — The Living Abyss

- Maintain local, independently replenishing Fangfish, Diver Zombie and Diver Skeleton populations in new and existing Abyssal Trench terrain.
- Compose underwater woodlands, coral gardens, Leviathan fossils, hydrothermal vents and swim-through stone arches using continuous habitats and the existing native seabed.
- Add recoverable Abysswood, porous crowns and vent chimneys with restrained local bubbles and ambient water sounds.
- Raise new Custodians to 150 HP with the Hunter phase at 75 HP. Preserve saved health, combat moves and terminal rewards.
- Space out monumental skeletons and reduce nearby aquatic hostile admissions after the owner dive. Keep the original smaller fossil banks between landmarks.

## 0.5.1-beta.3 — The Guardian of the Abyss

- Give the Custodian distinct Guardian and Hunter tactics, mobile recovery, bounded flanking and Riftstep, recurring physical Compression and coordinated pressure from surviving Enderkin.
- Add Tentacle Sweep and Abyssal Lunge, improve the five existing moves and keep native melee and projectile damage.
- Remap the Custodian's earless head from the Enderkin family and smooth swimming, attack and hurt animation on both aquatic Enderkin.
- Build a revision-nine sanctuary with one lootable chest containing two or three Ender Pearls. Keep the one-pearl defeat reward for historical revisions and preserve EE2 scarcity and terminal encounter records.

## 0.5.1-beta.2 — Life and Remnants of the Abyss

- Restore natural Diver Zombie and Diver Skeleton encounters throughout the Abyssal Trench with an independent undead schedule and placement based on the local seabed and water column.
- Furnish newly generated revision-seven Observatories with archives, storage chambers, workshops and dormant industrial remnants. Preserve the procedural expedition and historical site records.
- Place ordinary chests with finite, room-specific loot and recoverable native IC2 and BuildCraft infrastructure. Keep the Custodian's legitimate pearl and EE2 scarcity rules.
- Let finite revision-seven patrols materialize in their own fully stamped rooms when distant wings are unloaded. Keep full-site readiness for Custodian admission.

## 0.5.1-beta.1 — The Beauty of the Abyss

- Generate branching revision-six Sunken Observatories with terrain-adapted stairs, distinct flooded rooms and a deep Custodian vault. Retain layouts one through five and their encounter ledgers.
- Shape kelp canopies around winding clearings, separate luminous colonies with quiet water and build layered escarpments and forked fossil banks across chunk boundaries.
- Connect aquatic swim strokes, turns, casting, tentacle motion and native hit reactions. Keep the red flash readable in deep water and rebalance the aquatic hurt cues.
- Increase opportunities to encounter wild Fangfish in the deep Trench and preserve local aquatic encounter limits.
- Suppress residual submerged water quads at inset column bases and stacked archive grates.
- Preserve the finite Observatory population and nonrepeatable pearl reward.

## 0.5.1-alpha.4 — Custodian encounter and Ender Pearl scarcity

- Add an articulated, transforming aquatic Custodian with two phases and five moves: Elongated Strike, Abyssal Repulsion, Riftstep, Compression and Enderic Resonance.
- Bind a persistent Custodian to stamped Observatories, including the new buried revision-three plan. On legitimate defeat, the site issues one vanilla Ender Pearl.
- Remove ordinary native Enderman pearls and protect Ender Pearls and Eyes of Ender from EE2 replication while preserving physical items and the native Eye of Ender recipe.
- Add a marked owner save, native encounter and economy verification, and previews captured from the actual model. [Encounter](docs/engineering/abyssal-custodian.md) · [Scarcity](docs/engineering/ender-pearl-scarcity.md)

## 0.5.1-alpha.3 — Sunken Observatory and aquatic mobs

- Generate rare flooded observatories in newly explored Abyssal Trench terrain. Each ruin includes alternative routes and a reserved chamber for alpha.4.
- Add Fangfish, Diver Zombies and Diver Skeletons to natural ocean encounters. New Observatory sites use finite Abyssal Enderkin patrols with a one-handed cast. Revision-one sites retain their original populations.
- Compose new Observatory layouts from flooded room and passage modules at varied elevations. Cull water top faces under solid abyssal masonry and initialize lamp light across slice boundaries.
- Add a developer Observatory locator and native generation and persistence checks.

## 0.5.1-alpha.2 — Abyssal Trench generation and decoration

- Add seven abyssal building materials, five submerged organisms and six resource items with original textures.
- Add decorative crafting, support-aware underwater planting, four-segment Kelp and oriented Fan Coral.
- Blend abyssal excavation across native shallow terrain and coat exposed cliff faces. Apply a partial underwater lightmap lift while wearing the mask.
- Replace the Trench footprint with continuous warped geography, varied relief and independent habitats. Increase the equipped Underwater Mask water-fog distance multiplier to 3.5.
- Generate the Abyssal Trench in eligible new Default Overworld ocean chunks. Add deep valleys, fossil formations, marine colonies, sparse masonry and a development locator. The owner approved the Abyssal Trench and mask refinement after in-game testing. [Engineering and walkthrough](docs/engineering/abyssal-worldgen.md)

## 0.5.1-alpha.1 — Underwater equipment and Air Compressor

- Explore ordinary water with an Underwater Mask, a rechargeable Oxygen Tank and Flippers in vanilla armor slots.
- Recharge tanks at an LV IC2 Air Compressor with a tank slot and visible oxygen and EU readings.
- Preserve oxygen in each tank's item data and buffered EU in the compressor's world data.
- Include original pixel-art sprites, worn textures and a machine interface.
- Craft an Outboard Motor from IC2 and BuildCraft parts and fit it to a vanilla boat. The Motorboat uses ZTO Gasoline and retains fuel when recovered.

## 0.4.0-alpha.2 — Tactical site objectives and manual siege testing

- Call or cancel a local Site Siege from the Debug Hub, including daytime tests on a recognized site.
- Give a small site-bound group an open entrance, exterior frontage or one specialist objective.
- Let a Breacher force one eligible wooden door or fence gate. Hard structural breaching requires the explicit setting and permits at most two verified vanilla block removals.
- Report the active profile, site, route, tactical phase, actual insertions and outcome in the monitor.

## 0.4.0-alpha.1 — Site-targeted siege candidate

- Adds opt-in full-moon site sieges with persistent site identity, exterior skeleton approaches and bounded resolution.
- Preserves the shared major encounter boundary and saves a two-cycle site cooldown.
- Adds a Site Siege monitor to the Debug Hub. This candidate awaits owner gameplay acceptance.

## 0.3.0-alpha.4 — Compound settlements and Protected Interior

- Link corroborated work areas across small open courtyards while preserving stable site IDs and known three-dimensional parts.
- Assess local overhead cover and routes independently of settlement status.
- Provide read-only site and protection queries for the future SITE_SIEGE director, and migrate existing site records.

## 0.3.0-alpha.3 — Suspended cabins

- Recenter clipped cabin surveys and use cover from walked columns on the same floor.
- Keep existing site IDs when corroborated local construction modestly extends their bounds.
- Show survey age, anchor, clipping, utility evidence and separate storage details in the Debug Hub.

## 0.3.0-alpha.2 — Settlement candidates

- Observe supported manual placements, removals and BuildCraft Quarry excavation.
- Recognize small sites from connected construction, current geometry and corroborated local use. Older sites can qualify with inferred structure and repeated utility use while retaining unknown authorship.
- Keep recognized site IDs and approximate three-dimensional bounds across save and reopen.
- Expose the current decision, evidence and storage status in the local Settlement Recognition Debug Hub screen.

## 0.2.3-alpha.2 — Industrial survival and fieldwork

- Let Saboteurs dismantle one exposed BuildCraft, Additional Pipes, IC2 or RedPower transport component on Normal and Hard.
- Target exposed cable and tube installations during natural Enderkin selection. Block the approach or interrupt the dismantle to protect a line.
- Recover the original transport component when the carrier dies or finishes escaping.
- Suspend the experimental Vein Mining gesture and restore native Survival mining.
- Favor ordinary Enderkin in naturally covered caves while keeping the native hostile spawn budget.
- Keep naturally admitted magpies near the surface. A magpie may approach a player and steal one recoverable seed or feather from their backpack.
- Give fuel priority when using Shift-click in a fuel-burning furnace.
- Let Breachers force open wooden doors and fence gates on Normal and Hard.

[Industrial coverage and playtest](docs/agents/saboteur-industrial.md) · [Mining, furnaces and entrances](docs/agents/survival-023-alpha2-fieldwork.md)

## 0.2.3-alpha.1 — Biome ecology prototype

- Vary ordinary Enderkin roles by legacy biome family within the established hostile spawn budget.
- Add small forest magpies that walk, hop, fly, perch and investigate dropped seeds and feathers.
- Let a passing daytime Fugl occasionally hunt an exposed chicken.
- Add a Biome Ecology monitor to the local Debug Hub.

[Implementation and playtest](docs/agents/survival-023-implementation.md)

## 0.2.2-alpha.5 — Fugl stabilization

- Name the aerial predator Fugl in game and preserve its save identifier and spawn egg ID.
- Align the dive pose with the flight path, tuck the talons, and unfold the wings during recovery.
- Replace the creature calls with original raspy vocalizations and a distinct warning bark.
- Make an Electric Jetpack fault interrupt powered ascent for up to 46 ticks, with native steering, charge use and descent braking.
- Start the Survival Debug overlay hidden on fresh profiles and save the ON/OFF choice per client.

[Implementation and playtest](docs/agents/survival-022-aerial-predator.md)

## 0.2.2-alpha.4 — Jetpack weather and lunar aerial encounters

- Add rain and thunder exposure to the IC2 1.97 Electric Jetpack. Sustained powered flight can trigger a warning and a short lift fault with native descent braking.
- Add three original electrical cues, sparks, equipment status in the Survival inventory and an Electric Jetpack Weather panel in the Debug Hub.
- Let selected natural full-moon assaults spend one or two of their existing slots on aerial predators. The shared cooldown and fault recovery period limit overlapping pressure.

[Implementation and playtest](docs/agents/survival-022-aerial-predator.md)

## 0.2.2-alpha.3 — Aerial predator polish

- Narrow the predator's torso and limbs, elongate the spine and tail, and give it a hinged, fanged jaw and a revised pixel-art atlas.
- Align over a checked descent corridor before sounding the warning. A newly blocked launch can be retried within the existing hunt limit.
- Add original synthetic ambient, warning, dive, hurt and death sounds.

[Implementation and playtest](docs/agents/survival-022-aerial-predator.md)

## 0.2.2-alpha.2 — Aerial ecology and flock encounters

- Add natural Overworld wildlife and hunting encounters. Sustained exposure above local terrain favors airborne encounters. Near-ground encounters are rare and favor darkness.
- Admit one bounded encounter at a time. Territorial activity and difficulty can favor larger flocks, which stagger dives and disengage when the player escapes or takes cover.
- Add natural-admission and cooldown settings. The Aerial Predator debug view shows exposure, admission decisions, cooldown and the flock's attack turn.

[Implementation and playtest](docs/agents/survival-022-aerial-predator.md)

## 0.2.2-alpha.1 — Aerial predator prototype

- Add the Aerial Predator Spawn Egg for Creative testing. The predator flies in three dimensions, favors exposed airborne players, and uses a telegraphed dive with a fixed trajectory.
- Add its articulated wings, hooked bill, split tail, and original pixel-art atlas. Flight poses follow its hunt and movement.
- Add an Aerial Predator view to the Debug Hub for the nearest creature's target, destination, phase and recent failures.

[Implementation and playtest](docs/agents/survival-022-aerial-predator.md)

## 0.2.1 — Enderkin ecology and territorial survival

- Sustained territorial activity increases ordinary hostile pressure. Activity persists across saves, decays during absence, and can shape lunar assault admission when enabled.
- The Numpad 1 Debug Hub opens the Lunar Cycle, Survival & Assault, and Territorial Threat views. Read ordinary spawn counts separately from the threat recorded at lunar admission.
- All five Enderkin have Creative spawn eggs and can appear in ordinary Overworld survival with the companion agent. Each role has distinct mobility, and exposed supported industry increases the chance of meeting a Saboteur.
- The Tank uses telegraphed heavy strikes and can breach eligible walls on Hard when navigation stalls. Lunar placement can follow bounded routes around obstacles and beneath trees while retaining spawn clearance, cover, and population checks.
- The Thief steals recoverable inventory items. Sneaking with a vanilla compass shows a temporary Ender Trail. The Saboteur can steal empty supported BuildCraft item pipes and retains its existing temporary disruption behavior.
- The build stops before updating the published JARs if MCP reports a compile failure.

[Gameplay and settings](docs/agents/survival-021-implementation.md) · [Integration evidence](docs/agents/survival-021-integration.md)

## 0.2.0-alpha.6 — Enderkin bestiary (visual prototype)

- Add Tank and Thief Spawn Eggs for Creative inspection. The Tank has a broad, recessed silhouette and a weighted stride. The Thief has an asymmetric crouch, an alert idle pose and a quick reach.
- Bring Skirmisher and Breacher skin and eye colors closer to the original Enderman and Saboteur palettes.
- Tank combat, Thief theft and recovery, physical Saboteur component theft, encounter integration and balancing remain in development.

## 0.2.0-alpha.5 — Enderkin Saboteur

- Add a Creative-spawned Saboteur with a crouched model, luminous eyes, rapid pursuit and short blinks across clear, level ground.
- A visible, interruptible windup can pause new output from a ZTO Hopper for up to 80 ticks. Input, collection and stored stacks remain available. The pause expires automatically and is transient across saves.
- Support dedicated BuildCraft wooden extraction lines and RedPower Transposers drawing from a ZTO Hopper, BuildCraft liquid extraction from a Distillation Receiver, and the EE2-to-IC2 Alchemical Converter link. [Supported layouts](docs/agents/saboteur-industrial.md)
- Consolidate inventory gestures, moon rendering and the restored direct industrial hooks into one Prism-managed ZTOAgent. [Compatibility acceptance](docs/agents/compatibility-acceptance.md)
- Correct the Alchemical Converter's north and south EE2 packet source offsets. Existing converter saves use the same buffer format.
- Add local read-only diagnostics and a silent Tekkit Dev fixture for counterplay, transfers and recovery. [Rules and evidence](docs/agents/survival-02-alpha5-saboteur.md)

## 0.2.0-alpha.4 — Hard assault pressure

- Restore a bounded mix of skeletons and zombies in Hard full-moon assaults. A closed wooden entrance is vulnerable to native zombie behavior.
- Reserve existing active-population space for selected later-wave Enderkin when the experiment is enabled. The read-only assault snapshot identifies selected roles, cap deferrals, and the frozen admission difficulty. [Balance and verification](docs/agents/survival-02-alpha4.md)

## 0.2.0-alpha.3 — Contextual assault composition

- The opt-in territorial experiment freezes melee-led Quiet waves and a mixed melee/ranged Elevated opening on Easy and Normal. Ordinary keeps the legacy order. Hard keeps vanilla zombies out of assault waves to protect wooden doors.
- The read-only assault snapshot exposes ordered vanilla slots alongside the insertion records. [Design and verification](docs/agents/survival-02-alpha3.md)

## 0.2.0-alpha.2 — Regional threat and contextual assaults

- Require sustained local presence before recording territorial activity and favor still-active regions when the record cap is reached.
- Distinguish exposed terrain and swamps from ordinary Overworld environments with bounded biome-edge blending.
- Use one frozen admission profile to redistribute the existing full-moon assault waves when territorial adaptation is enabled. Show the decision and allocation in Dev Bridge. [Territorial contract](docs/agents/survival-02-alpha2.md)

## 0.2.0-alpha.1 — Territorial activity and threat

- Record bounded, decaying activity in local Overworld regions and persist it with the save.
- Combine activity with an independent biome signal and smooth activity across cell boundaries.
- Offer opt-in territorial tuning at natural full-moon assault admission. Quiet regions can reduce the configured budget by one slot.
- Expose the current local assessment and the budget selected at admission in Dev Bridge. [Territorial contract](docs/agents/survival-02-alpha1.md)

## 0.1.0-alpha.8 — Experimental Enderkin encounters

- Add opt-in Enderkin substitutions for waxing-gibbous patrols and later full-moon assault waves. Existing hostile budgets and population caps still apply.
- Check outdoor approaches and model clearance before placement, with a bounded fallback to ordinary composition.
- Consolidate startup settings, registry IDs and EMC rules in the unified configuration. Import existing values and keep recovery copies. [Settings and migration](docs/agents/configuration.md)
- Record special selection, placement failures and successful substitutions in Survival Debug and the read-only assault snapshot. [Configuration and playtest](docs/agents/survival-alpha8.md)

## 0.1.0-alpha.7 — Tactical hostile prototypes

- Add Skirmisher and Breacher prototypes with stable entity save names and Creative spawn eggs.
- Darken both Enderkin skins, keep their eyes visible in low light and refine walking, ranged release and barrier impact poses.
- Give the Skirmisher a hands-cast Ender Pulse with a moving faceted core, rotating violet contours and single-target collision.
- The Skirmisher repositions and telegraphs ranged attacks. The Breacher follows access routes and applies bounded, non-destructive pressure at nearby barriers.
- Retain the existing industrial OBJ pipeline after inspecting CodeChickenCore 0.5.3. See the [rendering audit](docs/agents/codechicken-rendering-audit.md).

## 0.1.0-alpha.6 — Outdoor pressure and fortification candidate

- Lunar patrols and full-moon player assaults can place Zombies and Skeletons on lit outdoor ground with open approaches. Ordinary spawning still uses vanilla lighting.
- Special encounters can leave slots empty when roofs, barriers, or terrain block placement. Survival Debug reports outdoor-light insertions and placement constraints.
- Set `lunarOutdoorLightPressure=false` and restart to restore alpha.5 placement. See the [alpha.6 acceptance record](docs/agents/survival-alpha6.md).

## 0.1.0-alpha.5 — Encounter composition and nocturnal survival candidate

- Give selected lunar patrol and assault enemies a single piece of gear, with phase and wave limits. Encounter gear carries no added loot.
- Use eligible Overworld beds to set a respawn point by day or night. Set `disableNightSkipping=false` to restore legacy sleep.
- With the existing inventory launch agent, Shift+Click armor into an empty matching slot in the local Survival inventory.

## 0.1.0-alpha.4 — Lunar pressure candidate

- Add small vanilla-mob patrols at natural first-quarter and waxing-gibbous dusks, with an independent `lunarPatrols` switch and counts in Survival Debug. Full-moon assaults retain their own schedule and settings.
- Pause and resume patrols with the singleplayer simulation. Retry placements in a short window later at night while retaining vanilla light and the existing terrain and population checks.

## 0.1.0-alpha.3 — Mob equipment candidate

- Allow explicit loadouts for vanilla Zombies and Skeletons in local play. Zombie swords affect melee damage, armor provides visible protection, and Skeletons retain their native ranged attack.
- Persist equipped items with the mob and release them once on death. A disposable viewing pen is available for owner testing. See the [compatibility and acceptance record](docs/agents/mob-equipment-acceptance.md).

## 0.1.0-alpha.2 — Lunar Assault gameplay

- Stage full-moon player assaults in three waves with bounded retries, active mob tracking and a separate nearby-hostile limit.
- Show wave timing, insertions, active mobs, skipped allocation and spawn constraints in Survival Debug.
- Add a repeatable [assault playtest world](docs/agents/survival-assault-alpha2.md#owner-playtest-world) with starter equipment and a natural full moon approaching dusk.

## 0.1.0-alpha.1 — Survival candidate

- Introduce the singleplayer full-moon player assault: bounded vanilla enemies, a short audible cue, and no automatic replay after a save is reopened.
- Adopt SemVer prereleases and record the Git SHA, dirty flag, UTC build time, and archive SHA-256 for the canonical legacy build. Tekkit Dev acceptance checks the running JAR.
- The old `0.7.0-distillation-prototype` identifier was a prototype label. This reset preserves registered block IDs, TileEntity names, and existing save schemas. The new encounter stores its own small record.
