# How do lunar, territory and settlements combine?

- ID: survival
- Category: system
- Scope: Lunar calendar, territorial activity, settlement recognition and encounter admission
- Reviewed: cec9cc1ac3625a791957b18508c0efec2018ccd4
- Implementation: implemented
- Evidence: [Survival foundations progress](../agents/survival-foundations-progress.md) records C1–C5 technical verification and the open C6 acceptance gates. [Lunar pressure](../agents/lunar-pressure.md) covers patrol policy.
- Sources: [Lunar implementation](../agents/lunar-cycle-implementation.md), [Territorial implementation](../agents/survival-02-alpha1.md), [Settlement implementation](../agents/survival-030-alpha4.md), [Site sieges](../agents/survival-040-alpha2.md), [Foundation decisions](../agents/survival-foundations-decisions.md)
- Related: [Encounters](encounters.md) · [Settlements](settlements.md) · [Persistence](persistence.md)
- Limits: Natural contact frequency, survivor accumulation and owner readability remain field and acceptance work. A warning, arrival, insertion and damage are separate events.
- Open: Which warning and contact patterns are legible to the owner across ordinary homes, waterfront sites and expeditions?
- Currency: current

## Explanation

An eight-day lunar calendar gives new worlds a known alignment and persists its phase, rewind protection and consumed boundary with the save. Full Moons are the peak, not the only active night. Every natural Full Moon is a theoretical site opportunity, subject to occupancy, an eligible defender, loaded exterior terrain and available population. The older one-in-three site lottery and sixteen-day cooldown were replaced; historical records still read through their original contract. See [decision D01 and D09](../agents/survival-foundations-decisions.md).

Territorial Activity samples local presence and returns on a bounded grid. It decays during absence and saturates; it can raise the ordinary hostile cap through local threat but never increases it indefinitely. Biome and return inputs feed an assessment the encounter director can freeze once at natural admission. Ordinary spawning still checks native terrain, light and population.

Settlement Recognition infers a persistent site from player activity, construction provenance, device use and corroborated geometry. It requires no claim block, bed, door or prescribed layout. Site identity survives migration and may extend through overlapping observations, including partial footprints. Protected Interior evaluates local geometry separately from site identity.

`PLAYER_ASSAULT` targets a player's vicinity and has no settlement identity. `SITE_SIEGE` targets a recognized site, uses its verified exterior for admission and selects a defender. Both use the same native population and loaded-terrain rules. Survivors released after an encounter remain ordinary native entities. The one ZTOAgent, local world session and owner observer boundaries are described in [Authority](authority.md).
