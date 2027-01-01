# Changelog

## 0.3.0-alpha.5 — Unreleased

- Add pre-export game rules and difficulty controls, including a Preserve map preset.

## 0.3.0-alpha.4 — Unreleased

- Add Normal, Flat, Void, Nether and End terrain choices to recording-to-world export. Recorded blocks remain unchanged.

## 0.3.0-alpha.3 — Unreleased

- Fix snapshot lookup for custom replay dimensions by exporting the viewed dimension into the new world’s overworld.
- Show export success and failure notifications in the replay editor.

## 0.3.0-alpha.2 — Unreleased

- Begin Phase 6 with an experimental paused-replay overworld snapshot exporter. In-game verification is pending.
- Defer Phase 5 until the remaining planned phases are complete.

## 0.3.0-alpha.1

- Preload FFmpeg after a replay opens and warm Flashback's export codec caches on the client thread.
- Add quick YouTube, Shorts, Reels and square formats to the batch and native export windows.
- Save and apply named export presets from Flashback's normal export window.
- User reported successful in-game checks of Phase 4 features. Warmup timing remains unmeasured.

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
