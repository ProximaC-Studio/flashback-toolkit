# Recording to world

The experimental converter creates a new singleplayer world in the Minecraft `saves` directory. It leaves the recording and existing worlds unchanged.

## Export

1. Open a replay, view the dimension you want to export, pause playback and finish any video export.
2. Open **Recording to world...** in the replay editor.
3. Leave **Scan entire recording** enabled to collect that dimension over the full replay. Turn it off to export the current snapshot instead.
4. Choose terrain, seed, game mode, initial time and weather, entity options, difficulty and game rules.
5. Select **Scan and export world** or **Export snapshot**. Keep the replay open and paused during the scan. Progress appears in the window. **Cancel scan** stops the scan without publishing a world.
6. After the success notification, return to the title screen and open the new world in Singleplayer.

The scan temporarily seeks through the replay and returns to the original tick. It can take a while for large recordings. Chunk serialization runs on the replay server thread and may cause pauses. Region writing and final validation run in the background. Closing Minecraft during export can leave a `.flashback-toolkit-export-*` staging directory in the game directory.

## What is reconstructed

- The scan follows received chunks and their block and block-entity updates in the selected replay dimension. Each chunk is saved in its latest observed state. Different chunks can therefore represent different times.
- The snapshot mode uses the recorded chunks available at the selected tick. It has a 2,048 chunk limit. The full scan has a 65,536 chunk limit and requires the source dimension to have the vanilla overworld height range.
- Recorded entities are sampled during the scan and saved by UUID in their last observed state. Entities that disappeared later may remain in the output, and brief entities between samples can be missed. Vanilla entities use Minecraft's entity serialization where possible.
- Players and player-shaped NPCs can be represented by named armor stands with a player head and recorded equipment. These are visual markers. Player inventories, movement, Citizens behavior, plugin data and full player skins or models are not reconstructed. Head appearance depends on Minecraft resolving the recorded profile.
- Only data available to the replay can be exported. Unrecorded chunks, server state and other dimensions are not included. Replay edits or missing packets may affect the observed result.

## World settings

Terrain type and seed control newly generated terrain outside the recorded chunks. **Normal**, **Flat**, **Void**, **Nether** and **End** are available. Nether and End select their terrain generators while the exported dimension retains overworld behavior. Expect seams at the boundary. The original seed is generally unknown.

Choose the initial game mode, time and weather in **World settings**. Recorded time and weather use the values at the tick where the scan began. Difficulty and rules are set before the world is first opened.

**Preserve map** disables random ticks, time and weather advancement, mob spawning, mob griefing and several destructive behaviors. Setting random tick speed to 0 can prevent ordinary ice from melting, and also stops other random-tick behavior such as crop growth. Scheduled updates, players and mods can still change blocks. **Customize game rules** exposes individual controls.

## Spawn and validation

The exporter searches recorded surface columns for a dry, supported space with two air blocks, avoiding common hazardous floors. It prefers a safe position near the initial viewer location. If none is found, export stops. It does not create a platform or search underground caves.

Before publishing, the exporter reads back level data and checks the presence and coordinates of every recorded chunk in the region files. Validation cannot guarantee that modded blocks, entity behavior or every game rule will work in the destination installation. Back up important recordings and verify the resulting world in game.
