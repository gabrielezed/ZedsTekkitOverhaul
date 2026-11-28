# Abyssal architecture

Revision seven keeps the procedural corridors, stairs, geology and arena from revision six. Bookshelves, iron bars and workshop benches occupy side recesses. Short native cable and pipe runs stop at gaps or dormant equipment. The placement plan reserves the center lane, connected side-port approaches and the Custodian volumes. The flooded-route check runs on the furnished cells, and patrol stations still require native clearance at admission. [Room composition](observatory-furnishing.md)

The revision-seven owner dive exposed blue water quads around native chests, bars, IC2 cables, and BuildCraft pipes, engines and tanks. The existing OptiFine face filter recognizes those blocks beside Abyssal masonry and checks for connected water around the contact before hiding the quad. It also handles top faces under submerged full furnishings. The visual correction applies to saved rooms and preserves genuine surfaces, dry interfaces and ordinary underwater builds outside Abyssal architecture.

The follow-up owner screenshots exposed ten remaining contacts at mixed grates, column bases, and the end of a pipe run. The short route around a face can pass through the shape of an adjacent partial block. These joins use a bounded check of both cells' immediate boundaries and a neighboring water cell with cover. An open boundary or an isolated source keeps the native face. The native probe exercises the recorded world coordinates, including the grate undersides.

Revision six composes an open forecourt, eroded supports and a roofed threshold from the surveyed sill. A masonry landing precedes each straight descent. Long entrance flights have an intermediate landing, and the final flat run meets the turning vestibule. In each oriented flight, only the lower row adjoining a one-block riser carries native stairs. The high half of that row faces uphill. Level rows use full masonry, and each stair run follows a single heading.

The modular catalog includes corridors, turns, T-junctions, crossings, rising or descending flights, columned galleries, observation rooms, archives, cisterns, collapsed rooms, loop links, a turning antechamber and the Custodian vault. Cisterns cut shallow sediment basins around a central swim lane. Archives place grates near the walls, and observation rooms use slab ledges. The arena has a tall vaulted profile, carved rear masonry and perimeter cover. Apertures connect coincident floor heights across both touching faces. Piece shells, source-water clearance and native stair metadata are evaluated together.

The revision-six owner visit exposed blue fluid quads beside a column on an inset pedestal and below the water layer between stacked archive grates. The pinned rendering filter now checks for connected water around the column shoulders or alongside both shelf layers. Dry edges retain their native water faces. Existing blocks and source-water state are unchanged because the correction only affects face visibility.

Revision five gives the Observatory three approaches keyed to the surveyed seabed. The strongest shoulder supports a broken outer wing, followed by two smaller thresholds descending into the ruin. The main cistern has a lowered sediment bed, a crossing and galleries at two elevations. The vault uses paired wall ribs and a deeper apse to frame the encounter while keeping both native approaches open. [Second artistic pass](../agents/survival-051-beta1.md)

Revision three places the Observatory beneath the existing Trench seabed. The survey samples the pinned native terrain provider before claiming chunks. It chooses the highest common floor that fits under at least three blocks of natural cover over the principal rooms. A short entry shaft opens between eroded supports and leads to a stepped gallery, recessed observation hall, side return and tall Custodian chamber. The site leaves the surrounding seabed profile in place. The deepest chamber floor stays above the native lava-bearing cave zone.

The old layout hashes, physical revision-one and revision-two plans, finite slot masks and Custodian records keep their original interpretation. A newly reserved site never writes into a previously loaded or stored footprint. A native slice containing foreign blocks is vetoed rather than carving through them. See [Sunken Observatory](sunken-observatory.md) for the site contract.

Revision four groups the portal, inner screen and vestibule using the surveyed approach datum. Gallery supports reuse bases, shafts and capitals. Slab soffits mark the main hall, and the Custodian chamber uses perimeter supports and a carved panel at its far end. Erosion follows continuous masonry patches with stronger exposure at low elevations. The two swim routes and the original arena volume remain available.

## Building palette

All IDs are the configurable default block IDs in the local pack.

| ID | Block | Recipe |
| ---: | --- | --- |
| 3044 | Abyssal Brick Stairs | Six Abyssal Bricks in a stair pattern yield four. |
| 3045 | Eroded Abyssal Brick Stairs | Six Eroded Abyssal Bricks in a stair pattern yield four. |
| 3046 | Abyssal Brick Slab | Three Abyssal Bricks in a row yield six. |
| 3047 | Abyssal Pillar | Three Abyssal Bricks vertically yield three. |
| 3048 | Carved Abyssal Bricks | Shapeless Abyssal Brick and Shellstone yield one. |
| 3049 | Abyssal Frieze | Three carved bricks in a row yield three. |
| 3050 | Abyssal Grate | Four eroded bricks around an empty center yield three. |
| 3051 | Abyssal Pedestal | A pillar between two slabs yields one. |

Stairs use the native stair renderer and stepped collision. Generated stairs carry the longitudinal orientation in native metadata. Slabs are low half-block ledges. The grate is a low pierced-texture plate with physical plate bounds, and the pedestal has inset bounds. Interior circulation checks use blocks fully occupied by source water. The matched agent masks OptiFine water quads against submerged stairs, slabs, grates and pedestals. It checks local water continuity before suppressing a contact face. The correction also applies in existing saves because generation, block identities, fluid metadata and collision stay native. The two owner screenshots showed source water at the stair-gallery slabs and around the pillar bases. Native fixture coverage includes each direction, an exposed pool, open water and lava. The visual playtest remains separate.

The lamp retains block ID 3038 and emission level five. Its front uses a narrow mineral aperture set directly into the Abyssal Brick face. Caps and rear faces use masonry borders. Revision-three lamps face the open passage, in paired supports or recessed chamber positions. Historical metadata-zero lamps retain a lit aperture on the four lateral faces.

`python artwork/tools/abyssal_architecture_assets.py` derives the new atlas cells directly from the owned masonry pixels and produces an architectural texture sheet. `python artwork/tools/textures.py export` updates the runtime atlas. The pinned Observatory probe writes native seabed projections, flooded interior plans and cross-sections into `dist-zto/observatory-refinement-previews`.
