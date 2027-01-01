# Recording to world

The experimental converter exports a snapshot of the currently viewed replay dimension, mapped into the new world’s overworld. It creates a new singleplayer world under the Minecraft game's `saves` directory. The original replay is unchanged.

## Usage

1. Open a Flashback replay and seek to the desired tick.
2. Pause playback and finish any video export.
3. Open **Recording to world...** from the replay editor menu.
4. Choose a **World type**, then select **Export snapshot** and wait for the output path to appear.
5. Return to the title screen and look for the new world in Singleplayer.

## World types

The choice controls terrain generated outside the recorded chunks, using seed 0. Recorded blocks retain their original coordinates and are never replaced by the selected generator.

- **Normal** uses the vanilla overworld generator.
- **Flat** uses Minecraft's default superflat preset.
- **Void** generates air with the void biome and no platform.
- **Nether** uses the vanilla Nether terrain generator.
- **End** uses the vanilla End terrain generator.

The exported level remains an overworld. Nether and End options change terrain generation, while sky, lighting rules, portals and other dimension behavior remain those of the overworld. The usual Nether and End dimensions remain available separately. Terrain seams can appear at the edge of recorded chunks.

Seek to visible terrain and keep the replay paused while the snapshot is captured. The viewed dimension can have a custom server name such as `minecraft:spawn3`. Capturing chunks runs on the replay server thread and may briefly freeze playback. Writing the files runs in the background. Closing Minecraft during export can leave a temporary `.flashback-toolkit-export-*` directory in the game directory.

## Game rules

Choose a **Rule preset** before exporting. The values are saved in the new world before its first load.

- **Vanilla** uses the standard values for the listed rules.
- **Preserve map** sets random tick speed to 0, freezes time and weather, disables mob spawning and mob griefing, and sets fire spread radius to 0.
- **Custom** lets you adjust random tick speed, time, weather, mob spawning, mob griefing, fire spread radius and keep inventory. Expand **Customize game rules** to edit any preset.
- **Difficulty** is independent of the preset and defaults to Peaceful.

For a map with ice, choose **Preserve map** or set **Random tick speed** to 0. Ordinary ice can melt from nearby block light through random ticks. This also stops other random-tick behavior such as crop growth and leaf decay. Scheduled updates, player actions and mods can still change blocks.

## Current limitations

- Only chunks marked as received by Flashback in the viewed dimension are exported. The exporter refuses snapshots with more than 2,048 marked chunks. The viewed dimension must have the same height range as the vanilla overworld.
- Other dimensions, entities including players and NPCs, inventories, server data and unrecorded chunks are not reconstructed. Available block entities are included through Minecraft's chunk serializer.
- Unrecorded terrain uses vanilla normal generation with seed 0. The original server seed and terrain outside the recording are generally unknown. Expect seams at the boundary.
- The new world uses creative mode. Its spawn is chosen in an available chunk near the replay viewer.
- This is an experimental first increment. Opening the generated world in Minecraft and verifying terrain and block entities still needs in-game testing. Keep a backup of important data.
- The integration uses Flashback 0.39.10's internal recorded-chunk index. If that field changes, export fails rather than falling back to arbitrary generated chunks.

## Planned work

Investigate collecting chunks over a replay interval, preserving additional dimensions and reconstructing supported entities and world state. Validate exported worlds in vanilla Minecraft and with modded blocks before treating the converter as stable.
