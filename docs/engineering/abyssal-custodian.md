# Abyssal Custodian

In revision six the Custodian's movement and Riftstep remain inside the arena. Natural admission requires a submerged player in the arena or its antechamber, with a clear native ray from a valid spawn point. Combat starts inside the same encounter volume and with a clear ray. An active Custodian can reposition while the diver takes cover inside the arena. The ray and territory checks keep encounters in neighboring galleries independent. Mining and alternative physical entry into the arena still work. Historical and manual encounters use their existing territory.

Survival 0.5.1-alpha.4 places an aquatic Enderman relative in the Sunken Observatory's deep chamber. Players can clear the galleries before entering, use masonry as cover, fight with ordinary or advanced equipment, and retreat for oxygen or supplies. Learning the creature's silhouette and cues creates an exploration advantage. The encounter uses the existing Observatory identity, terrain and finite population, leaving future regional progression independent of this local reward.

## Owner acceptance and future art direction

The owner accepted 0.5.1-alpha.4 for integration into main with reservations about the art direction. Further work on mob animation and textures remains an explicit priority, especially for the Abyssal Enderkin and Custodian. The current damage reactions are a step toward that work.

The Abyssal Trench and the Sunken Observatory should feel uncanny through their beauty. The landscape and the ruin should draw the player closer even as their visual character feels unfamiliar. Both currently fall short. Sparse spaces and visibly artificial layouts can make the setting feel empty. The next visual pass should give the biome and the ruin a stronger sense of place through terrain composition, material character, and the way the architecture meets the seabed.

The Observatory entrance is the owner's highest-priority visual redesign. The current approach and threshold are unsatisfactory. Rework the first view and the passage from natural trench to built ruin so the arrival carries the same sense of uncanny beauty intended for the interior. This direction records the owner's intent for a future pass. The entrance design itself remains open.

## Entity and model

New Custodians have 150 HP with native living-entity damage, hurt flash and positional sound integration. The full body measures 1.55 × 4.45 blocks. The Saboteur head and eyes and Thief body supply the remodeled atlas. Recessed vents are painted on the side faces of the head. The two extensible arms, rigid torso and four independently phased articulated tentacles retain a recognizable silhouette. Persistent swim samples drive partial-tick banking, slip and effort. Movement reaches the rear joints and tips with a delay. Native hurt recoil blends into the swim and recovery poses.

The strike uses the same shoulder, yaw, pitch and extension in combat and rendering. Sweep shares the tentacle roots, turn sector and pitch with the model. Lunge uses both shoulders, converging arms and a fixed three-dimensional direction after commitment. Native masonry clips limb reach. The lunge advances the actual body only through loaded, collision-free water within the arena. Dodge perpendicular to the committed path or use a solid obstruction. The sweep covers a forward sector at hip level and leaves space above, below and behind it.

## Combat

The Guardian favors the shrine, interception and spacing. The Hunter starts at 75 HP. A brief contraction, portal particles and a positional phase cue mark the change. The Hunter uses more vertical routes, stronger approaches and shorter Riftstep and Compression cooldowns. Both phases keep native damage eligibility. Ordinary bows and swords can hurt the Custodian throughout the fight. The higher durability and equipment effects of advanced Tekkit gear remain available through their normal paths.

The controller considers the diver's position, elevation, velocity toward the shrine, cover, recent damage and a bounded nearby arrow query. The arrow query checks the motion of arrows already in flight. Decisions are reconsidered every five ticks between committed moves. Attack utility depends on context, recent actions and cooldowns. Movement scores up to eight reachable directions and uses the existing bounded loaded-water route search when the direct lane is blocked. The target can leave the encounter while the Custodian returns to patrol. Health persists between visits.

| Move | Wind-up / active / recovery (ticks) | Effect |
| --- | --- | --- |
| Elongated Strike | 14 / 4 / 13 | 5 HP. Commits to one shoulder and stops at masonry. An occasional follow-up after a suitable opening uses the other arm. |
| Abyssal Repulsion | 17 / 1 / 13 | 2 HP and native motion away within 5.2 blocks. Solid cover interrupts the pulse. The Custodian starts its retreat at release. |
| Riftstep | 13 / 1 / 10 | Scores up to 16 loaded-water destinations for lateral angle, elevation, range, cover and shrine distance. Cues the chosen landing and rechecks occupancy and clearance at release. Cooldowns after recovery are 76 / 50 ticks. |
| Compression | 14 / 1 / 4 | Physically shrinks to 38% about the feet anchor. The smaller actor can swim, Riftstep and lunge for roughly 49 / 61 ticks after contraction begins to hold. Cooldowns after the move are 120 / 80 ticks. Expansion takes 16 ticks of clearance and can wait for room. |
| Enderic Resonance | 16 / 1 / 11 | Signals at most two surviving, loaded Enderkin from the same site. Assigns opposing approach angles within their leash and engagement rules. |
| Tentacle Sweep | 17 / 9 / 15 | 3 HP. Sweeps four reaching tentacles across a limited sector with one damage attempt. |
| Abyssal Lunge | 15 / 10 / 15 | 4 HP. Commits to a physical charge with both arms extended. The diver can leave the charge lane after commitment. |

The configured balance is provisional. Combat progress does not change world geometry or replace patrols. The Custodian uses the existing local encounter and treasure contracts and leaves future regional pearl allocation independent.

## Admission and persistence

The native admission check uses the stamped Observatory footprint and an eligible diver. Procedural revisions require the diver to enter the arena or its antechamber and expose a clear native ray from a valid spawn point. Alternative physical entry still works. The creature can move within the arena after a visible target takes cover.

The durable site record reserves an encounter UUID before insertion. Native entity NBT owns position, health, phase and scale. Reload accepts the canonical actor with the reserved UUID. Compression survives the save at its physical scale and tries to expand when the loaded geometry permits. Peaceful suspends the Custodian and preserves its health. The terminal record prevents a stale save or another actor from receiving a fresh encounter.

Beta.4 retains absolute saved health at the previous maximum of 80 or any lower value. A living Guardian below the new threshold transitions under the ordinary combat rules. Recorded Hunter state and defeat remain authoritative.

Revisions 1–8 retain the one-pearl defeat reward. Revision 9 places its pearls in the native sanctuary chest and records defeat independently. Creative eggs are independent of site ownership. [Reward semantics and crash boundaries](ender-pearl-scarcity.md)

[Candidate verification and disposable owner walkthrough](../agents/survival-051-beta3.md)
