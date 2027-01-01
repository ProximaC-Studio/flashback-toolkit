# Recording to world

The experimental converter exports the recorded chunks available at the paused tick into a new singleplayer world under Minecraft's `saves` directory. It leaves the recording and existing worlds unchanged. It does not seek through the replay.

## Export

1. Open a replay, seek to the desired terrain, pause playback and finish any video export.
2. Open **Recording to world...** in the replay editor.
3. Choose terrain, seed, game mode, initial time and weather, difficulty and game rules.
4. Select **Export snapshot** and wait for the output path notification.
5. Return to the title screen and open the new world in Singleplayer.

## Contents and settings

The viewed dimension is mapped to the new world's overworld. Only recorded chunks available at the selected tick are included, up to 2,048 chunks. The source dimension must have the vanilla overworld height range. Block entities are included through Minecraft's chunk serializer.

Available entities are serialized where possible. Players and player-shaped NPCs can be represented by named armor stands with player heads and equipment. These markers do not preserve player behavior, full skins, inventories or Citizens plugin data. Other dimensions and unrecorded chunks are excluded.

**Normal**, **Flat**, **Void**, **Nether** and **End** control terrain generated outside the recorded chunks. Nether and End retain overworld dimension behavior. Terrain seams can appear at the boundary. The original seed is generally unknown.

**Preserve map** disables random ticks, time and weather advancement, mob spawning, mob griefing and several destructive behaviors. Setting random tick speed to 0 can prevent ordinary ice from melting, and also stops other random-tick behavior such as crop growth. Scheduled updates, players and mods can still change blocks.

## Spawn and validation

The exporter searches recorded surface columns for a dry, supported space with two air blocks, avoiding common hazardous floors. It prefers a safe position near the replay viewer. If none is found, export stops.

Before publishing, the exporter reads back level data and checks recorded chunk coordinates, chunk status and entity region data. Validation cannot guarantee that modded blocks or entity behavior will work in the destination installation. Back up important recordings and verify the resulting world in game.

Chunk capture runs on the replay server thread and may briefly freeze playback. Region writing and validation run in the background. Closing Minecraft during export can leave a `.flashback-toolkit-export-*` staging directory in the game directory.
