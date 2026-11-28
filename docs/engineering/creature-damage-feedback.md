# Native creature damage feedback

The pinned Minecraft 1.2.5 `EntityLiving` path applies damage and armor before entering the native hurt window. A fresh hit sets a ten-tick timer, sends entity state 2 and emits either the hurt cue or the death cue. A repeated hit of equal strength during immunity emits no new event. A stronger hit during immunity can apply the damage difference under the existing native timing rules. ZTO keeps those semantics and its aquatic anatomical recoil.

The pinned `RenderLiving` implementation renders the main model at equal depth after the opaque pass. Its red channel is proportional to ambient brightness. The two emissive-eye renderers exclude their eye models from the inherited tint pass. The body still uses the native pass, whose red contribution is very dark at Trench light levels. The aquatic Enderkin, Custodian and Fangfish now add a limited low-light tint through the renderer's native color overlay. The body follows the same pose and depth as the normal model. The eye passes keep their additive blend and restore depth writes, color and lightmap before the hurt pass. No extra entity renderer or attack event is required.

Forge's sound handler registers packaged WAV URLs on each sound pool. SoundPool removes the extension, converts slashes into periods and folds numeric suffixes for ambient variants. The full keys in the table below were emitted by the native damage path. The pinned WAV codec decoded the shipped custom files as positional mono PCM. The pre-change hurt samples were 0.24 to 0.28 seconds. The Enderkin and Fangfish had relatively low RMS levels at −25.7 and −29.2 dBFS before their entity gain and distance attenuation. The Custodian registered and emitted its −16.4 dBFS sample. Its reported in-game absence has no confirmed playback failure in headless evidence. The three existing aquatic hurt cues are gained individually to peaks of −3, −2 and −5 dBFS for Enderkin, Custodian and Fangfish respectively. This preserves their recorded sounds and native positional attenuation.

| Registered creature | Hurt cue | Death cue | Native melee, projectile, immunity and sound events | Visible flash, reaction, eyes and death pose | Audible playback |
| --- | --- | --- | --- | --- | --- |
| Abyssal Custodian | `zto.custodian.hurt` | `zto.custodian.death` | PASS | NOT RUN | NOT RUN |
| Abyssal Enderkin | `zto.abyssalenderkin.hurt` | `zto.abyssalenderkin.death` | PASS | NOT RUN | NOT RUN |
| Abyssal Fangfish | `zto.guardian.hurt` | `zto.guardian.death` | PASS | NOT RUN | NOT RUN |
| Fugl | `zto.aerial.hurt` | `zto.aerial.death` | PASS | NOT RUN | NOT RUN |
| Skelebird | `zto.skelebird.hurt` | `zto.skelebird.death` | PASS | NOT RUN | NOT RUN |
| Diver Zombie | `mob.zombiehurt` | `mob.zombiedeath` | PASS | NOT RUN | NOT RUN |
| Diver Skeleton | `mob.skeletonhurt` | `mob.skeletonhurt` | PASS | NOT RUN | NOT RUN |
| Magpie | `damage.hurtflesh` | `damage.hurtflesh` | PASS | NOT RUN | NOT RUN |
| Breacher | `damage.hurtflesh` | `damage.hurtflesh` | PASS | NOT RUN | NOT RUN |
| Saboteur | `damage.hurtflesh` | `damage.hurtflesh` | PASS | NOT RUN | NOT RUN |
| Skirmisher | `damage.hurtflesh` | `damage.hurtflesh` | PASS | NOT RUN | NOT RUN |
| Tank | `damage.hurtflesh` | `damage.hurtflesh` | PASS | NOT RUN | NOT RUN |
| Thief | `damage.hurtflesh` | `damage.hurtflesh` | PASS | NOT RUN | NOT RUN |
| Siege Skeleton | `mob.skeletonhurt` | `mob.skeletonhurt` | PASS | NOT RUN | NOT RUN |
| Siege Zombie | `mob.zombiehurt` | `mob.zombiedeath` | PASS | NOT RUN | NOT RUN |

The Observatory probe enumerates the actual registered living ZTO entities, including the two internal siege variants. The latter remain excluded from the public _Spawn Eggs_ category. The owner fixture provides deep open water for aquatic eggs and a platform for the terrestrial roster. Verify the eyes and full-body flash in normal and compressed Custodian states, during swimming and attack transitions, and on the Enderkin during casting and recovery. Then render another creature, to check GL state recovery, and listen for the positional hurt and death cues in combat.
