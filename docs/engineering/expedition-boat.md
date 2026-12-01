# Expedition Boat

Survival 0.5.1-beta.5 gives a diving party a choice between the Motorboat for quick travel and an Expedition Boat for a longer stay offshore. A player can launch an empty hull, build shelter and storage, and add navigation and a complete LV diving station as resources permit. The construction and machinery interfaces use ordinary Tekkit items and leave the Abyssal Trench, Motorboat and fixed machines independently usable.

## Deck and movement

The native `ZTO.ExpeditionBoat` entity owns a 7 × 3 × 3 ship-local grid. Its roughly 9 × 5 hull is modeled around a level deck with low boarding openings on the sides. Size, selection, placement, collision and rendering share the same local geometry and heading. Five painted mounts reserve the forward controls and stern machinery. The rest of the grid accepts allowlisted full blocks, including planks, logs, glass, wool and glowstone. Glowstone and jack-o'-lanterns brighten nearby ship geometry through the vessel renderer. World light and mob spawning continue to use the world lighting system.

The pinned agent appends platform contacts to the native World collision query (`xd.a(Lnn;Lwu;)Ljava/util/List;`). Native player movement resolves those contacts, including ordinary gravity, jump, collision and edge handling. Rotated blocks supply bounded eighth-block contacts to the legacy axis-aligned movement solver. The entity validates its hull and superstructure against actual native block collision boxes. Each sweep tests translation and rotation in substeps of at most 0.05 blocks of corner travel. Rotation uses an expanded midpoint projection. Before each accepted movement substep, the entity also checks the supported player's swept body against world geometry.

Outside supporting water, the hull accelerates downward under gravity, including with the anchor down. A falling water column offers no buoyant surface. A landing in supporting water absorbs the fall. On solid ground a carried player takes ordinary fall damage after three blocks. A hard impact after at least five blocks wrecks the hull and drops its planks, installed modules, belt and cargo. Diesel and stored EU are lost in a wreck.

Launch by aiming at water. The hull tries the targeted block first, then positions up to three blocks farther along the aim direction. At each position it can turn broadside to fit beside a dock. Every placement still checks the full hull, the player and loaded terrain, and the search stops at a barrier or a break in supporting water.

The supported player keeps their own velocity and camera orientation. The ship carries deck contact and jumps initiated from deck contact while the player remains within the hull footprint. Helm input temporarily routes the local movement controls to propulsion. Sneaking restores the original player input immediately and the vessel coasts in neutral. The native singleplayer entity and chunk provider own save, reactivation and visibility. The vessel never forces distant chunks to load.

The pinned world entity-update pass (`xd.n()V`) brackets passenger transport. When a ship ticks before its passenger, the passenger's native tick snapshots an already transported position. The end of the pass restores the pre-transport position in both native interpolation histories. When the player ticks first, the native histories already agree with the ship and are used directly. Physics and mouse orientation continue to use the native player state.

The existing OptiFine renderer transformer adds a ship-local pick after native picking (`lr.a(F)V`). The nearest hit wins against native terrain and entity hits. Placement and removal repeat the reach and terrain checks at the authoritative pose. Marked mounts and construction cells consume ordinary held stacks only after installation succeeds. Left-click removes a supported block while stopped. Sneak-right-click places against a module instead of opening it. Unsupported blocks, including unadapted TileEntities, remain in hand.

## Machinery and resources

The stern center mount takes the Inboard Diesel Engine. The adjacent port mount takes the Alternator. A Drive Belt fits when both are installed and the vessel and engine are stopped. The next port mount accepts the actual IC2 BatBox item. The utility bay adjacent to it accepts the ZTO Air Compressor or a compatible IC2 LV machine. The Air Compressor requires open air in front of its grille in the deck grid and the world. A vanilla chest can occupy any free construction cell. Its ship-local inventory has 27 slots, independent of neighboring chests.

The BatBox, utility machines, chests and jack-o'-lanterns face the player on placement. Their facing is stored relative to the deck and rotates with the ship. While stopped, sneak-right-click with an empty hand to reorient one of these blocks. Old saves retain their original facing until a player turns the block. The Helm, Engine and Alternator keep their fixed mechanical alignment.

The bay resolves the native Electric Furnace, Macerator, Extractor, Compressor, Recycler, Canning Machine and Electrolyzer identities through IC2 1.97. Detached native inventories and recipe methods supply machine behavior. The boat pays processing directly from its BatBox and owns the tick, progress, display and saved cargo. The Recycler receives the current world's random source only during the native recipe operation. The Compressor uses native registered recipes and omits the fixed machine's adjacent-pump behavior. The Electrolyzer uses native charge and discharge operations against the onboard BatBox. World-dependent machines and higher-voltage equipment require their usual fixed installations.

Right-click opens the original IC2 screen for each supported machine and the BatBox. The ship container uses native slot positions and keeps ownership, range checks and transfers tied to the installed module. Battery and upgrade wells that have no onboard function are inactive. BatBox redstone controls are unavailable aboard. Sneak-right-click its casing with an IC2 Wrench to open the existing maintenance panel and discharge the buffer before removal.

| Resource | Rule |
| --- | --- |
| Diesel | 16,000 mB. The display uses the actual amount and includes fractional fuel. Storage is integer eighths of a mB. |
| Propulsion | Up to 0.65 blocks/tick forward and 0.20 in reverse. Accelerates progressively and coasts after control is released. |
| Base fuel | 1 mB/t with thrust, 0.25 mB/t in running neutral, zero while stopped. |
| Alternator | Up to 8 EU/t, governed by RPM and what the BatBox can accept. Each accepted EU consumes an additional 0.125 mB. |
| BatBox | 40,000 EU. The pinned IC2 1.97 item charging adapter enforces LV and item transfer limits. The onboard compressor consumes the shared fixed compressor work cycle directly from storage. |

Stationary generation at maximum load yields 6.4 EU/mB once idle fuel is included, below the 8.32 EU/mB refining cost. Propulsion raises the fuel cost further. Full storage and disconnected machinery consume no electrical-load fuel. The engine can stay running in neutral with the anchor down. Selecting propulsion raises the anchor.

The engine panel accepts the registered ZTO Diesel Bucket and returns the empty vanilla bucket. Feed an empty bucket into the stopped engine to recover each full 1,000 mB. The panel offers an explicit discard control for the final sub-bucket amount. The BatBox can charge tools or explicitly discharge the remaining buffer with the engine stopped. To dismantle, empty the relevant slot, stop the engine, sneak-click the engine or alternator to recover the belt, and clear fuel and EU. Nonempty module inventories and populated hulls refuse portable recovery. An empty hull returns one untagged hull item on a stationary sneak attack. Ordinary external damage leaves the structure and inventory available for controlled dismantling.

## Persistence and integrations

Native entity NBT stores the vessel UUID and pose. Schema 1 stores bounded cell records with native item or block ID, metadata, chest facing and any native ItemStacks. It also stores engine state, separate Diesel and EU counters, belt and anchor. Schema 2 adds the LV bay machine and its progress. Existing Air Compressor vessels keep their original schema and cargo. Loading bounds fuel and energy to capacity, validates IDs and types, and accepts only legal mounts with one record per cell and slot. Vessels with unknown schema versions preserve their stored data and disable operation pending a compatible version. Controls, motion and open screens are session state and reset on reload. The native chunk owns the complete vessel. Containers verify that the same cell is still installed and the player remains within range.

Only the native vessel entity owns resources. Portable hull and component items have no Diesel, energy, deck or chest state. The new items have no default EMC. Existing EE2 values, including those of native ingredients and ZTO fractions, follow their existing policies. Native EE2 can price an empty hull through a local profile, and its Condenser creates a new untagged stack. Installed machines stay outside the fixed-world IC2 EnergyNet and BuildCraft transport network. The isolated grid and separate machinery state preserve explicit integration points for future supported modules.

The Oxygen Tank keeps its existing `ZTO_OxygenTicks` NBT and 6,000-tick capacity. Readouts round remaining partial seconds up. The pinned `tw.b(Lnl;Laaw;Laan;II)V` overlay applies the native IC2-compatible durability-bar drawing to oxygen values for that item only. The full state hides the bar, a partial state uses the native red-to-green gradient, and an empty state keeps the trough with zero fill. Actual armor durability and the worn textures are unchanged.

## Artwork and verification

The wooden hull repeats a 16-texel patch of the installed vanilla boat skin per block, clipping the last repeat on short faces. The Diesel Engine and Alternator bind the installed BuildCraft iron-engine and IC2 machine textures. The chest uses Minecraft's chest model without a TileEntity. Onboard IC2 blocks use the legacy block face renderer and the installed IC2 atlas, including its operating textures. The pinned probe compares the Macerator's vertices and UV coordinates against a fixed world Macerator in both states and all four facings. Forge renders the five portable models from the same world geometry in inventory, hotbar, hand and dropped-item views. Run `python artwork/tools/expedition_assets.py` to regenerate the original README renders. In-game visual acceptance uses the owner walkthrough.

Run `zto-tools/test-zto-agent.ps1 -Focus expedition` in the pinned isolated pack. The probe uses native collision and item/container behavior, a scripted local player and an Anvil save. The supported target is Tekkit Classic 3.1.2 singleplayer. See the [candidate and owner walkthrough](../agents/survival-051-beta5.md).
