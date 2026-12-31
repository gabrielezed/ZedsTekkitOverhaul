# Which Tekkit systems and prototypes belong to the product?

- ID: industry
- Category: product
- Scope: Machine, energy, EMC, crafting and inventory integrations; prototype status
- Reviewed: cec9cc1ac3625a791957b18508c0efec2018ccd4
- Implementation: partial
- Evidence: [C4 progress](../agents/survival-foundations-progress.md) records matched single, buffered, redundant and shielded industrial supply and native component recovery. [Compatibility acceptance](../agents/compatibility-acceptance.md) records hook-level and outstanding physical checks. [C5 measurements](../agents/survival-foundations-progress.md) cover storage workloads.
- Sources: [Charter](../../PROJECT_VISION.md), [Integrations](../agents/integrations.md), [Distillation handoff](../agents/distillation.md), [EMC profile](../engineering/emc-profile.md), [Creative inventory](../engineering/creative-inventory-backport.md), [Inventory gestures](../engineering/inventory-drag.md)
- Related: [Direction](direction.md) · [Authority](authority.md) · [Evidence](evidence.md)
- Limits: Fractional distillation, advanced 5×5 crafting and the Foundry remain prototypes under review. The Foundry still lacks machine inventory, energy and processing. No new conversion or machine framework is authorized merely by its presence.
- Open: Which prototypes will be kept, migrated or retired, and which additional EMC/EU conversions can remain free of positive feedback loops?
- Currency: current

## Explanation

ZTO extends existing Tekkit systems instead of building a parallel technology tree. The directional Hopper, Distillation Receiver, Transposer and Alchemical Converter use native sided inventories, liquids, EE2 power and IC2 energy. EMC profiles fill compatibility gaps and can audit or apply owner settings while preserving mandatory exclusions for Ender Pearl and Eye of Ender. Optional mod classes stay behind reflective adapters; core bootstrap and generic machine logic do not depend on them.

Fractional distillation is an original prototype with seven placements, IC2 LV heating and BuildCraft liquid identities for four ZTO fractions. The Alchemical Converter keeps EE2-to-EU accounting separate with per-collector throughput limits. The Creative inventory backport adds asset-backed tabs and search, while crafting assistance, drag distribution, shift-click quick equip and NEI passthrough require both legacy container rules and live input verification. The Foundry is a placeable prototype with persistent rotor state and an OBJ renderer; its temporary structure validator is not a machine.

Inventory, crafting and machine IDs, recipes, EMC values and NBT are compatibility inputs. [Integration boundaries](../agents/integrations.md) and the [reference catalog](../reference/tekkit-classic-3.1.2/README.md) describe the pinned pack ABI. The [Saboteur industrial record](../agents/saboteur-industrial.md) lists which third-party transfers have a verified pause lease: ZTO-owned gates and selected native hooks, never a generic pause of arbitrary pipes or cables.
