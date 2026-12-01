# 1.1.3 — terrain cache shutdown and failed lookups

- Cancel tile cache expiry polling and release cached entries when a world closes. Terrain data already held by readers stays valid.
- Treat failed entries as cache misses during optional tile lookups. Required generation still reports failures and can retry the same tile.

Minecraft 1.21.1 / NeoForge / Java 21.

# 1.1.2 — terrain cache memory

- Expire completed terrain tiles after two minutes without access, releasing their cache references even when no further chunks generate.
- Trim retained tiles when generation finishes, while keeping tiles held by active readers valid.
- Limit speculative prefetch to four unfinished tiles across the game process. Required terrain requests still run and share any existing request for the same tile.

Minecraft 1.21.1 / NeoForge / Java 21.

# 1.1.1 — restored dungeon placement

- Removed Wildshape's dungeon spacing, density and cross-structure overlap rules. Structure mods use their own placement settings again.
- Removed structure overrides from the preset editor. Existing Wildshape worlds also ignore those overrides when loading older presets.

Minecraft 1.21.1 / NeoForge / Java 21. The placement change applies to newly generated chunks.

# 1.1.0 — inland rivers, mushroom islands and giant caverns

- Increased candidate density for selected Overworld dungeon sets by roughly 25%. Native checks, linked layouts and explicit preset overrides still apply, so the number of placed dungeons varies by seed.
- Kept deep and elevated inland river channels in river climate ranges, preventing their beds from being classified as marine habitat. Low coastal estuaries keep their native climate.
- Preserved Mushroom Fields across genuine mushroom island shores and later terrain classifications.
- Checked the full depth and support of native lush clay pools before placement, avoiding floating water and clay on thin shelves in large caverns.
- Screened Iron’s Spells ’n Spellbooks Catacombs foundations against Wildshape’s giant caverns before placing a start, reducing suspended terrain and structure fragments.

Minecraft 1.21.1 / NeoForge / Java 21. Terrain and structure changes apply as new chunks generate.

# 1.0.5-beta.1 — structure and worldgen audit

- Added bounded deterministic cross-set candidate screening with configurable 256/112-block major/minor center clearance, linked-layout preservation and optional native placement hooks.
- Retained native spacing defaults under unified screening to avoid compounded density reductions; explicit saved overrides remain unchanged.
- Added explicit nine-point surface footprint screening and server-authoritative NeoForge config; native underground/ocean/sky placement remains in control.
- Added 90 optional additive biome-tag overlays for current biome, crop, wildlife, dinosaur and aquatic habitats, including existing saves.
- Fixed lazy value publication, Cell pool bookkeeping, density cache wrapper allocations and duplicated erosion brush memory.
- Made newly generated strata deterministic across worker/initialization order; existing chunks remain untouched.
- Added relocated World Preview target and separate Generator Accelerator 2 aquifer/carver lifecycle support; removed duplicate optional mixin registration.
- Preserved native salts, weights, feature rates, saved presets and optional dependency isolation. Removed retired KnightQuest/Alex's Mobs habitat aliases.
- Verified 115 regressions, 25 flow/search checks and installed-server upgrade/save/reload fixtures.
- Identified an unresolved Generator Accelerator 1.6.2 / Regions Unexplored 0.6.3 startup conflict; GA2 ran through safe fallback only.
- Audited 56 exact dependency JARs. This beta does not guarantee all structure foundations, eliminate every sparse region or certify full-pack TPS; see the [historical audit and test results](https://github.com/Mikaaah/Towns-and-Kingdoms-Wildshape/blob/7c136fc44a215e82c56c5f7fcc0bcc2a85d578b6/docs/WORLDGEN_AUDIT_1.0.5.md).

# 1.0.4

- Fixed structure searches performing full river-network surveys on the server thread. Broad structure-locator checks now use a coarse terrain and climate estimate; actual chunk generation and ordinary biome searches retain their existing terrain paths.
- Prevented SkyLands island-anchor and structure-intersection biome probes from requesting full filtered Wildshape terrain tiles at remote sites, including neighboring-site checks.
- Isolated structure-search cell caching from normal and approximate generation queries, with scope restoration after nested calls and failures.
- Reused identical biome-region coastline calculations on each generation worker instead of recalculating them for every terrain cell. The cached values remain specific to their world and worker.

Minecraft 1.21.1 / NeoForge / Java 21. Saved preset data, noise height, terrain filters and generated chunks are preserved. C2ME remains optional. Full-pack TPS must be checked in the affected server; these changes address the paths identified in the two watchdog reports.

# 1.0.3

- Added optional SkyLands NeoForge Port 0.9.4 compatibility. Wildshape worlds receive the extra Overworld build space required for native sky islands, biomes, foliage and structures.
- Applied the height adjustment when world resources load, including saved Wildshape presets from 1.0.0–1.0.2. Preset ZIPs, world depth, terrain noise and other dimensions remain unchanged. Higher configured ceilings are retained.
- Kept SkyLands' own Lithostitched biome injection, island features, generation settings and spawn rules. SkyLands and its normal dependencies remain separate installations; Wildshape gains no required dependency.
- Added resource-policy regressions and an installed-server upgrade/save/reload fixture using the audited TNK3 biome stack.

Minecraft 1.21.1 / NeoForge / Java 21. Islands appear in newly generated chunks; previously generated or pregenerated chunks are not regenerated. The `wildshape` registry identity is unchanged.

# 1.0.2

- Fixed the concurrent cache-eviction crash reported in TNK3 issue #158. Eviction sorts immutable access-time snapshots, removes entries by identity and never closes published terrain data.
- Fixed underground aquifer sources and their clay beds surviving inside newly carved chambers as floating shelves. Surface water, authored cavern lakes, waterlogged blocks and protected cave habitats retain their safeguards.
- Scheduled both water and lava exposed by custom cave carving for fluid updates.
- Restricted the Streams carving guard to Wildshape's native raised-water volumes, allowing Streams to clear its own water and obsolete sources outside those volumes. Carving state is restored after exceptions and nested features.
- Added explicit compatibility profiles for Streams Reflowing 2.17.3 and 2.17.4, retaining the existing 2.15.2, 2.16.2 and 2.17.1 bindings. Unknown releases no longer activate the legacy actual-water hooks.
- Based surface-height checks on the chunk's actual solid ground, fixing missing topsoil when density shaping or structure adjustment differs from the predicted terrain height. Native biome materials, including Nature's Spirit highland terracotta, are preserved.

Minecraft 1.21.1 / NeoForge / Java 21. Existing worldgen corrections apply when new chunks generate; this update does not rewrite saved terrain or change the `wildshape` registry namespace.

# 1.0.1

- Fixed the client preset-export failure that blocked Wildshape world creation with Integrated Villages and other custom structure placements containing tagged exclusion zones.
- Kept custom placements in their native worldgen resources and applied preset spacing, salt, frequency and disable settings during world-resource loading, preserving native avoidance tags and placement codecs.
- Added regression coverage for tagged modded structure sets, saved custom settings and custom placements registered under vanilla IDs.

Minecraft 1.21.1 / NeoForge / Java 21. The mod ID, world type and configuration namespace remain `wildshape`; this patch does not introduce another registry rename.

# 1.0.0

- Updated Wildshape for the TNK3 Beta 1.0 mod list, including Nature’s Spirit 2.3.2 and the new dungeon and dimension mods.
- Extended Epic Structures’ dungeon and temple habitats into matching modded biomes while preserving native placement and linked dungeon/obelisk layouts.
- Added Croptopia crop and fruit-tree habitats for Regions Unexplored and Nature’s Spirit, retaining native generation rates.
- Preserved native cave ecosystems, creature spawning, structure protection and Streams/Flow Control support.
- Added verified Streams Reflowing 2.17.1 fluid hooks alongside the existing 2.15.2 and 2.16.2 integrations.
- Standardized the FML version and release filename as `1.0.0` using the TNK release system. NeoForge 1.21.1 / Java 21 only.

The mod ID remains `wildshape`. Replace the earlier terrain JAR; old `ultraterraforged` saves still require a separate migration.

# Wildshape 1.0.12-beta.2

- Completed the Wildshape rename: FML ID, registry/resource namespace, Java packages, config paths, commands, packets, translations, preset exports and developer/release tooling.
- Added non-destructive import of earlier settings and custom presets into `config/wildshape/`. Existing share codes remain readable.
- NeoForge 1.21.1 is the sole build/release target.
- This changes serialized registry identity: use a fresh world. Existing worlds require a separate migration; see [identity details](https://github.com/Mikaaah/Towns-and-Kingdoms-Wildshape/blob/7c136fc44a215e82c56c5f7fcc0bcc2a85d578b6/docs/WILDSHAPE_IDENTITY.md).

### Wildshape 1.0.12-beta.1 — 2026-11-08

* Protect native tagged cave habitats and Deep Dark from generic cavern repainting.
* Replace blanket modded structure spacing with explicit TNK3 Overworld dungeon rules. Restore native resource-landmark and other-dimension spacing.
* Connect verified TNK3 biomes to Integrated API, Alex’s Mobs, HAPI/Hybrid Aquatic, WilderNature, Cataclysm, Starcatcher, Bosses’Rise and Legendary Monsters habitat tags, retaining native spawn behavior.
* Reuse native Knight Quest/Legendary Monsters spawn data in matching modded habitats without copying weights or bypassing later removal rules.
* Add NeoForge Streams 2.16.2 / Flow Control 0.2.2 bindings while preserving the verified 2.15.2 adapter.
* Apply modded structure rules when dedicated-server registry resources load, after the initial vanilla-only preset export.
* Retain Integrated/YUNG custom placement codecs and exclusion zones when adjusting dungeon spacing.
* Prevent ores and storage blocks from becoming decorative rock strata.
* Keep Streams’ broad terrain surveys from generating filtered terrain tiles; preserve accurate structure heights.
* Make generated terrain column queries independent of cache contents and worker thread; restore temporary search state even after failures.
* Bound retained terrain tiles and keep published arrays safe for readers after eviction.
* Fix skerries flattening empty shallow ocean, null terrain context in Poisson placement, non-Wildshape spawn-finder interception and server retention in diagnostic logging.
* Apply Wildshape display/build branding while preserving existing registry IDs, presets, approved rivers, caverns, biome exclusions and mod surfaces.
* Add reproducible dependency inventory, regression coverage and an opt-in live-server compatibility check. See the November audit for verification and remaining limits.

---

### Wildshape 1.0.3 — 2026-10-20
* Prevent unsupported raised-water slabs and process the full exposed water face.
* Smooth steep river-mouth drops instead of keeping a large fall to satisfy the preferred gorge depth.
* Reuse bounded native-river snapshots for Streams currents after terrain tiles are recycled.
* Consolidate configuration in `config/wildshape/`, with automatic import of existing settings.
* Rename project/build resources and organize the integrated Streams code under the Wildshape package.
* Preserve world registry IDs and upstream API packages for compatibility. See [development notes](CHANGELOG-PERSONAL.md).

---

## Upstream changelog

### New in 1.0.3
* Alex's Caves: its cave biomes generate in Wildshape worlds about as often as in vanilla ones (#7). Alex's Caves chooses them by the climate at the centre of each of its cells, and Wildshape's land rarely reached the values it asks for; inland it now reads the value vanilla has over the same share of the world, so its own settings keep their meaning. Wildshape's caves stay out of its biomes. After Mikaaah's Terraforged-Alexs-Caves-Fix.
* Structures of every mod, Alex's Caves' underground chambers among them, can start near rivers: a rule meant for villages kept every structure away from rivers.
* Streams Reflowing: Wildshape's rivers get its currents, running the way the river flows, raised rivers too (discussion #3). This was Mikaaah's Wildshape-Streams-Currents add-on, which is no longer needed. Streams' own streams no longer cut away the water of Wildshape's rivers and lakes.
* No more air under raised rivers and lakes (#9): vanilla's and other mods' carvers took their water away, and Wildshape's own caves hollowed out the ground under them, leaving water hanging.
* Canyon walls are slopes again instead of columns of very different heights (#10): narrow canyons are shallower.
* Where a stream joins a river, the river's water no longer drops to the stream's level in a step with walls of water around it: the stream's last stretch rises to the river's level.
* Creating a world with Bye Pregen no longer crashes (#13).
* Generator Accelerator works with Wildshape: with it, chunks failed to generate.
* Fabric: reopening a world no longer crashes with "Biome decoration … Index -1 out of bounds" (#11), and a biome modifier that fails is logged and left out instead of stopping the world from loading.
* The Experimental continent type works: creating a world with it failed at once.
* Pillars in giant caverns stand in their lakes instead of ending at the water.
* With World Preview installed, chunks are no longer generated at full height, slower, for the rest of the session once a preview has been shown.
* With a second dimension on Wildshape's terrain, its caches no longer stop letting go of what they no longer need, so memory no longer grows for the rest of the session; more fixes from Mikaaah's audit (discussion #12).
* Terrain changes in newly generated chunks (canyons, streams where they join rivers, the ground under raised rivers and lakes, caves inside Alex's Caves' biomes), so existing worlds can show a seam where new chunks meet old ones.
* Thanks to Mikaaah for the Alex's Caves fix, the Streams Reflowing add-on and the audit this release builds on.

### New in 1.0.2
* Far less memory used while chunks generate, above all with Distant Horizons: every chunk waiting to be generated kept a whole stretch of Wildshape's terrain in memory, about 4 MB, long after it was done with it. With thousands of them waiting, memory filled up and the game slowed to a crawl.
* Rivers no longer run along walls above the land, and water no longer stands high above dry ground near rivers' sources. Rivers and lakes now take their water level from the land where they actually lie, so rivers sit a few blocks lower than before.
* Lakes no longer build wide raised platforms around themselves.
* Rivers Follow the Land is on the Terrain tab too: turn it off for the original rivers, all cut down to sea level.
* Terrain changes along rivers and lakes above the sea, in newly generated chunks, so existing worlds can show a seam where new chunks meet old ones. Presets with Rivers Follow the Land off, like the original TerraForged presets, generate as before.

### New in 1.0.1
* Other dimensions generate as their own again. With TerraBlender installed, the Nether, the Aether, Deeper Darker and other dimensions were cut off chunk by chunk at the overworld's height, in flat steps, and got its rivers and lakes.
* Without TerraBlender, generating the Nether or the End crashed the server.
* No more shipwrecks and ocean ruins on dry ground: islands and peninsulas no longer get ocean biomes.
* New worlds leave vanilla's overworld density functions alone, so modded dimensions built on them keep their own terrain. Existing worlds keep the preset they were created with.
* Works next to C2ME's OpenCL module: Wildshape's worlds generate as usual instead of stopping the game; vanilla dimensions still use the graphics card.
* Fabric: needs Fabric API 0.102.0+1.21.1 or newer (it asked for 0.116.17+1.21.1).
* Terrain is the same as in 1.0.0; only biomes on islands and peninsulas change, in newly generated chunks.

### New in 1.0.0
* Vanilla's variant biomes generate: cherry groves, sunflower plains, ice spikes, bamboo and sparse jungles, old growth birch forests and pine taigas, frozen peaks, eroded badlands and windswept savannas. They never did: every region got the plain version of its biome.
* Wetlands are swamps and mangrove swamps, and rivers are rivers and frozen rivers, as in vanilla.
* Chunks get the biome `/locate` finds. A chunk could get another biome than the one `/locate` reported there, even a land biome in the sea.
* Works next to ModernFix: its world generation optimization no longer fails to apply.
* Terrain is the same as in 0.1.0-alpha.1; biomes and trees differ, so in existing worlds new chunks can meet old ones at a visible seam.

### Wildshape
* Wildshape is a continuation of ReTerraForged (by raccoonman, Steveplays28 and EdoEquin0x), which continued TerraForged (by dags and Won-Ton). Full credit and history are in the README and this repository, a fork of ReTerraForged.
* It has its own mod id, `wildshape`, and isn't compatible with worlds made with ReTerraForged. The first start copies `config/reterraforged` to `config/wildshape`, keeping saved presets and modpack setups. Dedicated servers use `level-type=wildshape:wildshape`.
* The first release for Minecraft 1.21.1, on Fabric (with Fabric API) and NeoForge 21.1. Its terrain generation is the same as in the 1.20.1 release.

### Creating worlds
* A Terrain tab in Create World: presets, the main settings as sliders, and a live map of the result. Wildshape is the default world type (configurable).
* The full editor a click away, with search, per-page reset and a marker on changed settings.
* Built-in presets (Default, Archipelago, Supercontinent, Highlands, Prairie, Badlands, Frozen North, Tropics, Volcanic Isles, Waterlands, Patchwork, and the original TerraForged presets); save your own or share them as codes.
* Dedicated servers create worlds from `config/wildshape/server-preset.json`; modpacks can ship presets and choose the default.

### Terrain
* Landforms: buttes and mesas, canyons, sea cliffs and stacks, volcanic surfaces, fjords, atolls, dunes, tors, salt flats, alluvial fans, glacial valleys and cirques, moraines and drumlins, barrier islands and lagoons, karst with sinkholes and cenotes, river deltas.
* Rivers wind through the land; rivers and lakes can sit above the sea and step down in waterfalls, frozen in the cold; river beds and banks suit their setting; gorges.
* Coasts: peninsulas, headlands and bays, coastal islands and tombolos, spits, skerries, volcanic island arcs, river and lake islands.
* Oceans: continental shelves, submarine canyons, trenches, seamounts and guyots, mid-ocean ridges with hydrothermal vents, blue holes, coral reefs, sand waves, whale falls, and sand, gravel and clay sea floors.
* Caves shaped by the land, biomes untouched: underground rivers, springs, karst caves, lava tubes, sea caves and arches, layered caves, giant caverns, rock shelters, glacier caves; cave mouths in slopes.
* A snow line that depends on which way slopes face; rock layers from vanilla and modded stone.
* `/wildshape locate <terrain>` finds landforms and puts you on their surface.

### Performance
* The Terrain tab recommends performance mods and shows which are installed: C2ME, Noisium(ed), Lithium, ModernFix, AllTheLeaks (NeoForge) and Sodium. With them, new land generates as fast as vanilla or faster.
* C2ME OpenCL is listed as optional: it needs Java 25 and a graphics card with OpenCL, and crashes the game together with Noisium(ed), so install one or the other.
* Rock shelters no longer recompute the terrain for every block around a chunk (up to a third faster chunk generation in badlands and plateaus).

### Fixes
* Fixed an ArrayIndexOutOfBoundsException generating chunks, from terrain tiles reused after being closed.
* Fixed from ReTerraForged: rivers generated before the terrain (no rivers at all), missing cave and structure settings, presets losing their scales, `/rtf locate` (now `/wildshape locate`) sending players to random places, bare rock over the sea floor, and a crash placing some trees.
