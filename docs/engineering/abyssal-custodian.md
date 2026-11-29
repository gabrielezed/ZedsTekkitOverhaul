# Abyssal Custodian

In revision six the Custodian's movement and Riftstep remain inside the arena. Natural admission requires a submerged player in the arena or its antechamber, with a clear native ray from a valid spawn point. Combat starts inside the same encounter volume and with a clear ray. An active Custodian can reposition while the diver takes cover inside the arena. The ray and territory checks keep encounters in neighboring galleries independent. Mining and alternative physical entry into the arena still work. Historical and manual encounters use their existing territory.

Survival 0.5.1-alpha.4 places an aquatic Enderman relative in the Sunken Observatory's deep chamber. Players can clear the galleries before entering, use masonry as cover, fight with ordinary or advanced equipment, and retreat for oxygen or supplies. Learning the creature's silhouette and cues creates an exploration advantage. The encounter uses the existing Observatory identity, terrain and finite population, leaving future regional progression independent of this local reward.

## Owner acceptance and future art direction

The owner accepted 0.5.1-alpha.4 for integration into main with reservations about the art direction. Further work on mob animation and textures remains an explicit priority, especially for the Abyssal Enderkin and Custodian. The current damage reactions are a step toward that work.

The Abyssal Trench and the Sunken Observatory should feel uncanny through their beauty. The landscape and the ruin should draw the player closer even as their visual character feels unfamiliar. Both currently fall short. Sparse spaces and visibly artificial layouts can make the setting feel empty. The next visual pass should give the biome and the ruin a stronger sense of place through terrain composition, material character, and the way the architecture meets the seabed.

The Observatory entrance is the owner's highest-priority visual redesign. The current approach and threshold are unsatisfactory. Rework the first view and the passage from natural trench to built ruin so the arrival carries the same sense of uncanny beauty intended for the interior. This direction records the owner's intent for a future pass. The entrance design itself remains open.

## Entity, model and resources

The beta.1 second pass adds a deeper head, flared gills and a ribbed shoulder mantle from the existing Enderkin texture family. The front and rear tentacle pairs carry the same stroke at successive phases. Movement trails the appendages and a turn reaches the tips after the body banks. During a committed strike the native shoulder, direction and extension still determine the rendered arm.

`ZTO.AbyssalCustodian` is a registered legacy living entity with the native hostile marker, no natural spawn table or egg, and a stable 1.55 × 4.45 block body box. It breathes in water and retains native health, armor and damage attribution. It uses the existing loaded-water swim sweeps and bounded route search. Idle movement thrust is 0.09 blocks/tick, cruising 0.13, and phase-two repositioning 0.17 before drag. The controller bounds swimming by the chamber, permits pursuit at the entrances, and returns toward the center on retreat. The original construction remains mutable.

The redesigned body carries four individually phased four-part tentacles. Front and rear roots are separated in depth and width. Tapered upper arms and separate forearms deform around the shoulder and elbow. The narrow neck allows independent head tracking. The body turns at bounded rates while the renderer interpolates across the shortest yaw arc. The strike commits its own direction and shares shoulder coordinates between Java hit geometry and model.

The body and eye atlases are 128 × 128. Their faces remap original Thief and Saboteur textures at nearest-neighbor resolution. The gills and ribs add small original accents. The model holds the torso, neck and shoulders at fixed anatomical dimensions. Awakening, phase change, Riftstep and Resonance use lean, arm lift and tentacle spread. The renderer reads authoritative strike length and whole-body scale. Horizontal slip, vertical movement and turn rate shape the swimming pose and tentacle follow-through. The head tracks the diver independently.

Run `python artwork/tools/custodian_assets.py` then export the textures. After MCP compilation, run `python artwork/tools/custodian_previews.py` for poses, scale and the enderic family sheet under `artwork/previews/custodian`. Set `ZTO_REFINEMENT_BASELINE` to the old local mod JAR to include the previous Enderkin atlas. The preview recorder uses the authored Java model and native UV quads.

Fresh native damage animates a directional head and body recoil, followed by a delayed tentacle curl. The model keeps the committed striking arm aligned with the authoritative attack geometry. The same recoil applies at compressed scale. The headless model capture writes `hurt-reactions.png` beside the combat poses.

Beta.1 adds small mineral-grey accents along the tentacles. Successive joints trail the swimming motion with different phase offsets. Repulsion crosses from contraction to expansion over a short visual envelope, and Riftstep opens into a post-arrival lift. Physical strike alignment, Compression size, damage and attack timing remain gameplay-owned.

## Combat

The creature starts at 80 HP. A vulnerable diver within 17 blocks who enters the chamber territory can trigger a 24-tick awakening. Phase two starts once at 40 HP or below after the active attack cycle. It has a 28-tick transformation, shorter Riftstep cooldown and more frequent repositioning. Damage values and attack timings carry across both phases.

| Attack | Wind-up / active / recovery | Effect |
| --- | --- | --- |
| Elongated Strike | 22 / 6 / 34 ticks | Alternates arms. Locks aim six ticks before release. A 0.17-block half-width sweep from the selected shoulder stops at native block collision and attempts one hit on the nearest intersected diver. Maximum visible reach is 4.85 blocks and Normal damage is 5 HP. |
| Abyssal Repulsion | 34 / 1 / 42 ticks | A single water shock within 6 blocks applies 2 HP on Normal and a distance-scaled radial impulse up to 0.46 blocks/tick. Solid cover interrupts the effect. Independent cooldown is 108 ticks after recovery. |
| Riftstep | 18 / 1 / 22 ticks | Samples up to 16 chamber destinations 4–9 blocks away with vertical variation and a 3-block target margin. Rechecks water, loaded chunks, body and animation clearance, and occupancy before moving the same entity. Cooldown is 132 ticks in phase one and 92 in phase two after recovery. |
| Compression | 26 / 48 / 48 ticks minimum | Shrinks the entire rendered body and native collision to 38%, swims physically at up to 0.23 blocks/tick, and re-expands only after checking loaded water, arena bounds, masonry and actors. It does no added damage. |
| Enderic Resonance | 26 / 1 / 32 ticks | Signals at most two living, loaded, same-site Enderkin for 48 ticks. Eligible actors approach using their existing swimming, pursuit and casting constraints. Independent cooldown is 220 ticks after recovery. Revision-one fish cannot respond. |

Context and cooldowns affect attack choice. The previous selection receives lower weight. The player can break line of sight, move out of the locked strike, use vertical space or retreat. The Custodian applies no oxygen cost, forced player displacement through blocks, arena lock, healing, replacement minions or boss bar.

The combat controller tracks recent damage taken from its diver. Two sustained melee hits can prompt Repulsion or a brief swim away. Two accepted projectile hits can prompt a lateral and vertical maneuver, Compression or Riftstep. A reactive maneuver spends a 96-tick opportunity in phase one or 78 ticks in phase two. Committed attacks resolve before reactive movement; an eligible recovery can already start repositioning. Swim destinations use loaded-water sweeps. Riftstep samples up to 16 full-body landings, favors a useful angle and elevation, then rechecks clearance and diver distance on release. Compression samples paths for its smaller collision box and resumes pursuit only after a validated expansion. It remains possible to wound the boss during every phase.

Compression preserves the feet anchor, native identity, health, damage eligibility and encounter state. Expansion takes at least 24 ticks, followed by recovery. If geometry blocks expansion, the Custodian remains smaller and looks for clearance. The native scale is saved in entity NBT. Original alpha.4 actors from before the resize field reopen at 55% and use the same validated expansion path. Compression cooldown is 280 ticks in phase one and 205 in phase two.

## Admission and persistence

Observatory layout revisions one through five are eligible once their persisted footprint is complete, loaded, stamped and populated. Admission checks hostile difficulty, the nearby diver and native water clearance. The full-body bounds come from that layout's chamber. Modifications are never repaired. Failed geometry can defer initial admission. This policy uses the existing Anvil provider and site stamp hooks.

A versioned file adjacent to the site record binds its site identity to a generated encounter UUID. A synced atomic replacement reserves it before native insertion. Native NBT owns actor position, health and phase. On load, site ownership and UUID must match the record. The lowest native entity ID among nearby copies of the same authorized actor is canonical. Peaceful suspends the fight and preserves the actor. Retreat preserves health and resets the current attack. Terminal defeat consumes the local reward before a normal Ender Pearl item enters the native drop list. [Reward and crash semantics](ender-pearl-scarcity.md)

The entity is written by the ordinary chunk saver. I/O failures fail closed. Loss of the actor after a durable reservation, including interrupted insertion or an unsaved chunk, can leave the encounter reserved without a living Custodian. It cannot be recreated automatically with fresh health or a fresh reward.

## Owner walkthrough

Build and install the matching local-dev pair. `zto-tools/test-zto-agent.ps1 -Focus custodian -CustodianOwnerSave -PackJava java` exports the marked **ZTO Sunken Observatory - Procedural** Creative save. It starts on a platform above a native revision-six entrance with diving gear, test architecture and a coordinate sheet. [Owner save coordinates](../agents/survival-051-beta1.md#owner-save)

1. Open Creative inventory and select **Spawn Eggs**. Use the five aquatic eggs against a submerged face or aim into open water. The Custodian needs a clear volume roughly five blocks tall. Spawn an Abyssal Enderkin near the manual Custodian to exercise Resonance.
2. Switch the disposable world to Survival using the pack's NEI game mode control. Observe strike, pressure, teleport, resonance and Compression. Use cover to evade the strike and pressure. Watch for shorter teleport cooldowns after half health.
3. Follow the seabed under the platform to the eroded entrance. Evaluate the stairs, patrol spacing and how the rooms guide exploration. Find the chamber from the entrance. Retreat and return to confirm health, then defeat the legitimate actor and check the single pearl after saving and reopening.
4. The existing **Numpad 1 → Biome Ecology → Observatory** developer view remains available with `-Dzto.dev=true`. Ordinary Creative eggs need no developer flag.

The focused native fixture verifies three new plans, both historical revisions, temporary egg insertion, native attack geometry, physical Compression, collision-blocked expansion, scale NBT and reward regressions. The observational graphics, underwater partial-block seams, sound timing and live Creative interaction require owner review.
