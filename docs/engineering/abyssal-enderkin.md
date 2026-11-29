# Abyssal Enderkin

Revision-six sites draw finite actor stations from the admitted connector graph. Chambers, crossings and early branches take priority. Each selected piece holds at most one station, and the existing admission pacing, engagement limits and terminal slot records continue to apply. Native hit and death feedback is documented in the [creature damage audit](creature-damage-feedback.md).

Beta.3 keeps the existing model and palette. Per-actor swim phases advance continuously with speed. Filtered vertical effort and turn rate carry through the torso, shins and fins. The right arm eases onto the unbanked launch rig and returns to the current swim cycle after firing or cancellation. The shoulder and hand match the native projectile at release. Hurt recoil blends through the torso and balancing arm during the cast. Resonance can direct current site patrols toward different angles while preserving their casting and pursuit limits.

The beta.1 second pass gives the caster flared gills, separate shins and broad trailing fins. Swim effort pitches the torso and banks it through turns. The knees and fins lag behind the same stroke. Casting brings the upper body upright and keeps the right shoulder and arm on the native launch rig. The recoil phase blends the right side back into the swim posture.

Small Enderkin patrol the galleries and attack from several elevations. They advance inside maximum casting range before stopping, retreat to a wider buffer when crowded and hold position during recharge while the target stays in range and visible. The one-arm casting pose distinguishes them from the Skirmisher. The dark indigo body has separate side gill geometry, a narrow torso, restrained lavender eyes and short kicking fins. The model uses the original 64×64 `/zed/textures/abyssal/enderkin.png` UVs and five positional mono cues under `/zed/sounds/abyssalenderkin/`.

The owner refinement copies and remaps the existing Saboteur head and eyes and the Thief torso, arms and legs into the aquatic UV layout. The gill ribs are local accents. The one-arm attack retains the original shoulder, elbow and projectile origin. The eye layer uses its own pass and restores native render state.

Native damage animates a compact head and torso flinch, widened gills, a defensive arm draw and a delayed swimming kick. The active casting arm stays aligned with the native pulse origin.

The Enderkin has 12 HP and looks for a vulnerable diver within 16 blocks. It tries to shoot from approximately 5–12 blocks, uses lateral and vertical movement when crowded, and gives up when it leaves its movement territory or loses a physical route. Up to three may engage a diver and two may wind up. Active Custodian combat limits engagement to two, and strike and pressure windows limit wind-up to one. An 18-tick right-arm wind-up is interrupted by cover or a dry retreat. It fires one 2 HP energy wave and needs 58 ticks before another shot. The left arm stays in a balancing pose.

The arm's pitch defines the charge effect and projectile origin. The source is offset at the right shoulder and projected to the hand using body yaw and the arm angle. The existing pulse collision orders solid and entity intersections, retains the living shooter as damage owner, and expires without saving or loading chunks. For an aquatic caster, the ray ignores volume-less marine organisms. A fellow Enderkin can intercept and dissipate a wave without taking damage. The Skirmisher retains its original render, gameplay and collision path.

Revisions two and three use these minions. Egg-created actors use a temporary local home independent of site slots. An admitted site reserves one of its layout-specific slots before insertion. Native entity data holds the site identity, slot, home and health, while the site records reservations and terminal outcomes. Death and Peaceful retirement consume the slot. Eviction keeps living actors eligible for native reload. Older revisions continue to use their original Fangfish slots and records. [Layout and compatibility](sunken-observatory.md)

Beta.1 adds cooler ribs on the fins and uses travel speed to weight the swim kick. The torso and balancing arm rise during casting while the firing-side pose keeps the original projectile alignment. Revision four uses the same finite patrol policy as revision three.

The native probe verifies right-hand launch, live damage, masonry interception, bounded ecology and population persistence. Visual gill readability, bow and arm silhouettes, positional sound and balance remain playtest items.
