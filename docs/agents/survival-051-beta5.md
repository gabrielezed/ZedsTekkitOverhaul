# Survival 0.5.1-beta.5 — Offshore Expeditions

The Expedition Boat extends the Survival 0.5.1 dive loop with a mobile place to build, restock and recharge. The refining chain, LV tools and fixed Air Compressor carry their existing roles into the expedition. See the [engineering contract](../engineering/expedition-boat.md).

## Owner playtest

Generate the disposable save with `zto-tools/test-zto-agent.ps1 -Focus expedition -ExpeditionOwnerSave`. Extract the single **ZTO Offshore Expeditions - LV Bay** folder into the Tekkit Dev instance's `minecraft/saves`. Use the `local-dev` beta.5 build and its matching Prism-managed ZTOAgent. The save contains a `.zto-disposable` marker.

| Place | Coordinates |
| --- | --- |
| Dock and spawn | 291, 61, 285 |
| Supply chest | 291, 61, 284 |
| Empty Expedition Boat | 291.5, 61.03, 292.75 |
| Helm and Diesel Engine fitted | 302.5, 61.03, 292.75 |
| Fully equipped expedition vessel | 313.5, 61.03, 292.75 |
| Practice dive, above the sand shelf | 314, 60, 308. The shelf is at Y45. |

1. Take the kit from the shore chest. Board the empty hull at the stern or swim to one of the openings in the side rails and jump onto the deck. Walk the edges, leave the deck and board again.
2. Right-click the marked forward center cell with the Helm and the stern center cell with the Diesel Engine. Facing forward, the other stern mounts take the Alternator, BatBox and Air Compressor in that order. Right-click the stopped engine with the Drive Belt after the Alternator is installed. Test a cabin with the supplied planks and glass, try a Chest and a Glowstone block, then try an unsupported furnace.
3. Open the Diesel Engine. Feed a Diesel Bucket into **In** and collect the empty bucket from **Out**. Start the engine and watch the panel while stationary. Right-click the helm, use W/S for forward/reverse and A/D to steer, then press Sneak to release. Walk and jump while the hull coasts. Approach the dock slowly and test clearance under an ordinary overhead beam.
4. Stop with the hull over the practice dive. Use **Anchor** in the engine panel or sneak-right-click the empty hull surface with an empty hand. Leave the engine running in neutral. Observe the belt and BatBox charge, then charge the Mining Drill and an Oxygen Tank. Clear the space immediately ahead of the compressor grille if it reports a blocked air intake. Empty the compressor and try a Macerator in its mount with one piece of iron ore.
5. Save and reopen after moving beyond a chunk boundary. Check the chest contents, anchor, stored Diesel, EU and tank oxygen. Walk off to the practice dive and return. Compare the Oxygen Tank tooltip and hotbar against a charged and a partly discharged IC2 tool, and check the Air Compressor at more than one GUI scale.
6. Stop the engine and fill empty buckets from the panel. Check the residual fuel control, then sneak-right-click the BatBox with an IC2 Wrench to access its discharge control. Empty the chests and machine slots, sneak-left-click an engine or alternator to release the belt, then recover each module. Sneak-left-click the empty hull for its portable item.

The utility bay also accepts the Electric Furnace, Macerator, Extractor, IC2 Compressor, Recycler, Canning Machine and Electrolyzer. The Electrolyzer uses the adjacent onboard BatBox and its native charge and discharge thresholds. World-dependent machines such as the Miner, Pump and Magnetizer require fixed installations. The Induction Furnace and MFSU require a higher voltage tier.

The pinned native fixture covers the seven IC2 machines, the Air Compressor, cargo recovery, EU debits and Forge model registration. Graphical acceptance and owner playtest acceptance are recorded independently.
