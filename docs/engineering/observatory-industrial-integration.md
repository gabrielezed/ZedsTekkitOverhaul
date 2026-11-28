# Native industrial furnishing

The pinned Minecraft 1.2.5 provider still reserves a fresh slice on disk before writing integer block IDs into its sections. Static furnishings use that same chunk-owned pass. Stateful positions are left as source water and listed in a transient queue keyed to the exact fresh chunk. The ModLoader surface callback runs after the native provider populated and attached that chunk. It consumes the queue entry before inspecting the stamp and expected source-water cells. Native placement creates the owning TileEntity. Positions stay inside a chunk's border and a run keeps its paired segments in one chunk.

| Component | Native binding and initial state |
| --- | --- |
| IC2 1.97 insulated copper | `Ic2Items.insulatedCopperCableBlock` and matching `insulatedCopperCableItem`. The pinned pack uses block 228, subtype 0. The native block constructs `TileEntityCable`, which queues its EnergyNet registration during validation. |
| IC2 1.97 Generator | `Ic2Items.generator`. The pinned pack uses block 246, subtype 0. The native tile starts with empty slots, zero stored EU and fuel, and an inward facing. |
| BuildCraft 2.2.14 pipes | `BuildCraftTransport.genericPipeBlock` and the concrete registered `pipeItemsCobblestone` or `pipeLiquidsStone` item. The native block's coordinate-aware `createPipe` places the pipe in BuildCraft's PersistentWorld before the `TileGenericPipe` binds it. Native tile and transport initialization discover the adjacent segments. |
| BuildCraft Steam Engine | `BuildCraftEnergy.engineBlock`, subtype 1. The native `TileEngine` initializes with a local orientation and no fuel, energy or redstone supply. |
| BuildCraft Tank | `BuildCraftFactory.tankBlock` creates an empty `TileTank` with its native capacity of 16 buckets. |

The runtime uses registered fields and item stacks for identities. Optional modules can be absent, in which case their positions remain flooded and their loot entries are omitted. Installations provide no pumps, extraction inputs or automated power. Native item drops, cable recovery, wrench probability and item or liquid transport remain under their mods' ownership. Initial placement avoids neighbor notifications that turn adjacent source water into flowing blocks. The tiles discover their initial neighbors through their native lifecycle.

## Persistence and interrupted generation

The durable slice reservation and the Anvil chunk are independent writes. A crash between reservation and native serialization can permanently omit some or all of that slice's furniture. Reopened chunks never enter the initial-placement queue. A later visit can neither replay loot nor reset an altered machine or rebuild salvaged parts. A changed expected cell is skipped during the one initial callback. Revisions one through six have no furnishings to initiate. [Site ownership](sunken-observatory.md)
