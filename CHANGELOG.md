# Changelog

## 0.2.0-alpha.7 — Unreleased

- Add smooth movement as a cut transition for the camera and matching loaded entities.
- Interpolate rendered poses with adjustable duration in playback and export.

## 0.2.0-alpha.6 — Unreleased

- Replace video-only cuts with adjustable crossfades in playback and export.
- Blend the last outgoing image into incoming frames without moving entities.

## 0.2.0-alpha.5 — Unreleased

- Add per-cut hard and video-only modes. Video-only cuts leave replay playback continuous.

## 0.2.0-alpha.4 — Unreleased

- Compact cut rows and use a small delete button. Fit and clip labels to prevent overlap in narrow panels. Hover a row for precise times and duration.

## 0.2.0-alpha.3 — Unreleased

- Redesign the cuts panel with a scrollable selection list, time ranges, durations and inline deletion.

## 0.2.0-alpha.2 — Unreleased

- Add cuts around the playhead in one click and resize their timeline handles.

## 0.2.0-alpha.1

- Add experimental non-destructive replay cuts, preview skipping and single-video export filtering.
- Save cut ranges per scene and provide cut undo/redo controls.
- In-game synchronization and export testing remain pending.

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
