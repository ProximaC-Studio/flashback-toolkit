# Flashback Toolkit

An unofficial, client-side Fabric addon for [Flashback](https://github.com/Moulberry/Flashback) that adds audio editing, replay cuts, batch export and framing guides to the replay editor.

**Development version 0.4.0-alpha.1:** This version targets Minecraft 1.21.11 and Flashback 0.39.10. The project builds and its standalone model checks pass. Recording-to-world export remains experimental. Keep a backup of important replay projects.

## Installation

The mod requires Java 21, Fabric Loader 0.19.5 or later, Fabric API for Minecraft 1.21.11, and Flashback 0.39.10. Download the release JAR from [GitHub Releases](https://github.com/ProximaC-Studio/flashback-toolkit/releases), or build it as described below. Place the Toolkit JAR from `build/libs/` in the Minecraft `mods` directory alongside those dependencies. Choose the JAR without `-sources` in its name.

## Features

### Audio editing

Select an imported audio keyframe in the Flashback timeline to edit its volume and fade durations with sliders styled like Flashback’s FOV control. Open **Advanced** for precise source start and end controls. Volume ranges from 0 to 2, with 1 representing the original level. Times are in seconds. The source end slider shows the effective end of the file by default. The source file remains unchanged.

Use **Split all audio at playhead** in the replay editor menu bar to split each enabled audio track that has a clip spanning the playhead. Flashback's undo and redo history handles the split. Move keyframes using the native timeline controls and adjust source times in the keyframe editor.

The colored line over the waveform shows the volume envelope, including fades. The bottom represents 0% and the top 200%.

Hover near the left or right edge of an audio bar until the horizontal resize cursor appears. Drag the edge to trim or extend the clip. Left-edge dragging also moves its timeline start. Extension is limited by the source file and neighboring keyframes. Changes are recorded in Flashback's undo/redo history when you release the mouse.

To split one clip, place the playhead inside it, right-click the audio bar and choose **Split at playhead**. Each resulting clip has its own trim handles. **Split all audio at playhead** remains available in the menu bar.

Audio settings are stored with the keyframes in the replay project. The addon applies the gain during Flashback's audio handling for preview and export. Verify both on a short test export before relying on them. Resaving the project without the addon may discard its settings. Keep the referenced audio files available.

### Batch export and presets

The normal Flashback export window includes **Toolkit presets**. Apply a quick format or save the current export settings under a name. Named presets are shared with the batch window. Quick formats set resolution, frame rate and editable H.264 bitrate targets.

After a replay opens, Toolkit preloads FFmpeg in the background and warms Flashback's codec caches over client ticks. This can reduce the first export menu delay. It does not accelerate rendering, and the improvement has yet to be measured in game.

Open **Queue All Scenes...** from the replay editor menu bar. Select scenes, choose a time range, set the filename pattern and enter an existing output directory. Save or load named presets in the batch window. Presets are stored in `config/flashback-toolkit/export-presets.json` relative to the Minecraft game directory.

The batch tool adds jobs to Flashback's render queue. Open the queue and start rendering when ready. An invalid or empty destination falls back to Flashback's default export directory if it exists, then to the game directory. Check the destination before rendering.

Filename patterns support `%scene%`, `%seq%`, `%date%`, `%time%` and `%replay%`. The sequence starting number also affects Flashback's shared export counter.

### Framing guides and video sizes

Open **Toolkit framing guides** to show an aspect-ratio overlay with optional center lines, rule of thirds and a safe area. Choose landscape 16:9, vertical 9:16, square 1:1, portrait 4:5 or a custom ratio. Guide settings are saved in `config/flashback-toolkit/framing.properties`.

The overlay is a preview aid. Set the output dimensions in the batch export window using the size buttons or custom resolution. Vertical 1080 uses 1080 × 1920 and portrait 4:5 uses 1080 × 1350. The overlay does not crop or reframe the camera automatically.

### Replay cuts (experimental)

Open **Replay cuts...** to mark ranges to omit. The original recording and keyframes remain unchanged. Playback and exports skip marked ranges. Choose hard cuts, crossfades or smooth movement for each cut. See [Replay cuts](docs/REPLAY_CUTS.md) for the workflow and current limitations.

### Recording to world (experimental)

Use **Recording to world...** while the replay is paused to export recorded chunks in the viewed dimension into a new singleplayer world. Choose Normal, Flat, Void, Nether or End for newly generated terrain. Set game rules before export, including a Preserve map preset to help prevent ice melting. Scan the entire recording for chunks and sampled entities, or export the paused snapshot. Player-shaped NPCs can use armor stand markers. Additional dimensions are excluded. See [Recording to world](docs/RECORDING_TO_WORLD.md) for limitations and instructions.

## Build and development

Install JDK 25 for Gradle and a JDK 21 toolchain for compiling the mod. Minecraft itself runs on Java 21. Then run

```sh
./gradlew build
./gradlew runClient
```

Gradle downloads Minecraft, Fabric and Flashback dependencies. To build using a local copy of the official Flashback 0.39.10 JAR, pass its absolute path.

```sh
./gradlew build -PflashbackJar=/absolute/path/to/flashback-0.39.10.jar
```

Run `./gradlew modelChecks` for the standalone audio, framing, cut and world-rule model checks. The build also runs these checks. They do not exercise Minecraft or the audio device. The client launch requires a graphical environment and downloads game assets.

See [ROADMAP.md](ROADMAP.md) for planned work and verification status. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for attribution. Toolkit is MIT licensed and is not affiliated with Moulberry or the Flashback project.
