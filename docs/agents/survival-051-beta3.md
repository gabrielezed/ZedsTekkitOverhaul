# Survival 0.5.1-beta.3 — The Guardian of the Abyss

## Encounter and compatibility

The sanctuary gives the expedition a visible destination and rewards preparation, terrain use, combat or theft. The Guardian controls space around the shrine and the Hunter presses the diver using shorter cooldowns and more vertical routes below half health. Native damage and Tekkit equipment effects remain in the ordinary combat path. Tentacle Sweep and Abyssal Lunge are physical, readable attacks. The Enderkin retain their own ranged role.

Revision 9 affects newly reserved sites only. It reuses the room graph, native furnishing callback and immutable site identity. Historical layouts retain the one-pearl defeat reward. Revision 9 stores the pearl stack in a native chest and records defeat independently. Both use the same finite patrol and terminal encounter records. This candidate leaves the global pearl budget and lost-pearl recovery design open. [Combat and save contract](../engineering/abyssal-custodian.md) · [Pearl policy](../engineering/ender-pearl-scarcity.md)

## Owner playtest

Use the installed **Tekkit Dev** instance with the matching local-dev mod and managed agent. Extract the marked **ZTO Sunken Observatory - Guardian** directory from the exported ZIP into the instance's `minecraft/saves` directory. Keep the ZIP for fresh copies. The included `Dive locations.txt` has the seed's landmarks.

| Landmark on seed 32022 | X, Y, Z |
| --- | --- |
| Platform and surface equipment | -2327, 65, -329 |
| Buried Observatory entrance | -2327, 33, -329 |
| Sanctuary entrance | -2358, 17, -294 |
| Shrine chest | -2358, 18, -278 |

1. Take the mask, flippers, charged tanks, iron sword, bow and arrows from the platform chest. Follow the descent and fight once with ordinary equipment. Change depth and use cover to break the Custodian's approach. Observe the half-health transition, sweeping tentacles and committed charge.
2. Leave the chamber, return and check that the same damaged actor is still there. Compare the fight with the patrols intact and after clearing the galleries on a fresh copy.
3. On a separate copy, draw the Custodian away and take the pearls while it lives. Exit, save and reopen. Check the empty chest, then break it and reopen. On another copy, finish the encounter and check that killing the Custodian produces no pearl drop.
4. Repeat with the charged QuantumSuit and Nano Saber from the separate platform chest. Check the swim and casting poses, charge cues, hurt flashes and sound timing at normal play distance.

## Verification

- Use the canonical local-dev build to compile and reobfuscate with MCP and verify archive artwork. The build sidecars bind the exact tested pair to their Git source and artwork profile.
- Run `zto-tools/test-zto-agent.ps1 -Focus observatory -CustodianOwnerSave` for the pinned native pack, tactical drills, Observatory generation and state checks. The scripted diver provides repeatable pressure and movement. These drills measure behavior under controlled conditions. The owner playtest determines encounter quality.
- Run `py artwork/tools/custodian_previews.py` after MCP compilation to record pose geometry and animation frames. The recorder checks the four physical rigs, rigid torso and whole-body scale. Render the native sanctuary snapshot with `py artwork/tools/abyssal_scene_previews.py dist-zto/observatory-beta3-previews/owner-sanctuary.zvox`.
- Graphical client, live audio, ordinary GUI interaction and owner balance acceptance are **NOT RUN** without an input-isolated guest or an owner playtest.
