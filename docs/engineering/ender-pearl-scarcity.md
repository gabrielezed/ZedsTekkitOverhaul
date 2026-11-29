# Ender Pearl scarcity

Revision-nine Observatories generate one vanilla chest in the terminal sanctuary. Its single stack contains two or three Ender Pearls determined by the immutable site layout. The native TileEntity owns collection and persistence. Divers can steal the treasure while the Custodian lives, break the chest or lose the pearls through ordinary item behavior. The stamped slice and one-time furnishing callback prevent replacement of the chest or its contents. Revision-nine defeat records the terminal encounter without issuing a pearl.

Revisions 1–8 keep their original layouts and the single site-owned Custodian pearl. Ordinary side-room chest pools use their existing allowlist and exclude pearls and eyes. Vanilla Stronghold treasure retains its own pools. Generated IC2 and BuildCraft salvage follows normal recovery and existing EMC mappings. The world-wide budget and policy for lost pearls remain open design decisions. [Treasure pools](observatory-furnishing.md)

## Defeat and duplicates

The native drop callback lets only the canonical actor with the reserved encounter UUID commit the terminal site record. For revisions 1–8, ZTO then submits one pearl to the native drop list, independent of Looting. A repeated callback or duplicate actor sees the terminal record. Peaceful, unload, administrative removal and manual creatures carry no Observatory reward.

Persistence favors finite treasure if a saved chunk or actor snapshot is lost. A crash after recording a historical defeat can lose its item. An interrupted initial slice or furnishing can lose a revision-nine chest. An interrupted actor insertion can leave a reservation without a living guardian. These cases use ordinary world recovery and grant no automatically restored resources.

## Sources and EE2

In the pinned Tekkit overlay, the native Enderman (`jg`) rolls its normal pearl loot with Looting, then hands its captured drops to Forge 3.3.8.164. ZTO removes only vanilla pearl item stacks from the exact native Enderman's drop list. Ordinary ZTO terrestrial and aquatic Enderkin have no pearl loot path. Their attacks, routine drops and spawning are independent of the restriction.

ZTO removes the whole runtime item identities for Ender Pearl and Eye of Ender from EE2's EMC map before the first world. It reapplies the exclusion after EE2 external integration and when publishing a configured APPLY profile. An explicit SET for either identity rejects that optional profile with a diagnostic. Compatibility defaults, AUDIT and invalid profiles all retain the mandatory exclusion. Positive EMC for unrelated identities and stored EMC are preserved.

| Path | Pinned implementation evidence |
| --- | --- |
| Energy Condenser | Target price is read through `EEMaps.getEMC`. A zero price prevents the production loop even with a pre-existing target and stored energy. The physical target stack remains. |
| Transmutation Tablet and portable tablet | Both use `TransTabletData`. Target and learned output generation require positive EMC. Ordinary learning requires an exchangeable stack. Previously learned entries and Tome knowledge cannot create positive EMC. |
| Collectors and relays | The three Collectors convert through EE2's fuel upgrade registry. The protected identities are absent from that registry. Relays supply EMC to production machines. |
| Other EE2 production | The shipped default EMC entries priced pearls at 1,024 EMC and derived Eye of Ender price from its ingredients. The inspected special recipes and Philosopher's Stone conversions contain no direct renewable recipe for either item. |
| Native crafting and exploration | The Eye of Ender recipe still consumes a real pearl and Blaze Powder. A thrown eye can return as an item or break normally. Native Stronghold chest corridors can contain one pearl per loot roll. Existing generated loot, existing physical items, Stronghold behavior, and portal activation are preserved. |

Native validation exercises both protected item lookups, a funded Condenser with an existing target, Tablet output selection and native Enderman deaths alongside the legitimate reward. GUI clicking, complete pack-wide third-party loot enumeration, and automated Forge or EE2 compatibility on other pack versions require separate acceptance.
