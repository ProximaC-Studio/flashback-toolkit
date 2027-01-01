# Changelog

## 0.4.0-alpha.4

- Remove full-recording scanning and automatic seeking. World export uses the paused snapshot again.

## 0.4.0-alpha.3

- Resume scan progress checks even when Flashback is already at the requested tick.
- Allow exporting the current snapshot or collected chunks directly.

## 0.4.0-alpha.2

- Fix full-recording scans stopping on Flashback’s intermediate seek ticks.

## 0.4.0-alpha.1 (unreleased)

- Scan the selected dimension across the recording, retaining received chunks and block updates.
- Export sampled entities and optional player/NPC armor stand markers.
- Add seed, game mode, initial time, weather and additional game rules.
- Search for a safe surface spawn and validate staged region files before publishing.

Full scans and entity reconstruction require in-game verification.

## 0.3.0

### Export tools

- Add quick YouTube, Shorts, Reels and square formats to the batch and native export windows.
- Save and apply named export presets from Flashback's normal export window.
- Preload FFmpeg after a replay opens and warm export codec caches on the client thread. The first-menu timing improvement remains unmeasured.

### Recording to world

- Add experimental paused-replay snapshot export into a separate singleplayer world, including custom replay dimensions with a matching overworld height range.
- Choose Normal, Flat, Void, Nether or End for newly generated terrain. Nether and End choices retain overworld dimension behavior.
- Set game rules and difficulty before export, with a Preserve map preset to help prevent ordinary ice melting.
- Show export success and failure notifications in the replay editor.

Snapshot export includes recorded chunks from the viewed dimension. Entities, additional dimensions and server data are not reconstructed. Keep a backup of important recordings.

### Roadmap

- Defer on-screen editing elements until the other planned phases are complete.

## 0.2.0

- Add non-destructive replay cuts with timeline handles, selection, deletion and undo/redo.
- Add hard cuts, adjustable crossfades and smooth camera and entity movement.
- Apply cuts to playback and single-video export. Existing video-only cuts migrate to crossfades.
- Improve cut panel layout and save cuts per scene.

Replay cuts and transitions remain experimental. In-game visual and export verification is pending. Test short exports before using important projects.

## 0.1.0

Initial release for Minecraft 1.21.11 and Flashback 0.39.10.

### Audio
- Volume and fade sliders with a visible volume envelope over the waveform.
- Drag clip edges to trim or extend within the source and neighboring keyframes.
- Split a clip at the playhead with undo/redo support.
- Precise source start/end sliders are available under the collapsed **Advanced** section.

### Export and framing
- Queue scenes with custom destinations, filename patterns and saved export presets.
- Set common landscape, vertical, square and portrait dimensions.
- Display configurable aspect-ratio, center, thirds and safe-area guides.

### Compatibility and verification
- Requires Fabric Loader 0.19.5 or later, Fabric API for Minecraft 1.21.11, Java 21 and Flashback 0.39.10.
- The build and model checks pass. Timeline interaction and audio/export behavior still require in-game verification.
- Replay cuts, timelapse synchronization fixes and the future research phases remain planned.
