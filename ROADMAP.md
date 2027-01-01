# Roadmap

## Phase 1 — Audio editor

- Implemented in the development build: per-keyframe volume, source trim, fade settings and project serialization.
- Implemented: gain integration in Flashback's playback path, which is also used during export.
- Verify in game: fades, seeking, overlapping tracks, save/reload and exported audio at multiple frame rates and speeds.
- Investigate and fix audio timing and waveform scaling during timelapses. The current implementation does not establish a complete fix for these Flashback issues.

## Phase 2 — Timeline editing

- Implemented: split enabled audio clips at the playhead using Flashback history.
- Implemented: draggable clip edges with source and neighboring-keyframe limits, per-clip splitting and a volume envelope over the waveform.
- Planned: further waveform interaction and verification of edge dragging in game.
- Verify split boundaries, fade continuity and undo/redo in game.

## Phase 3 — Replay cuts

- Planned: mark cut boundaries, remove ranges non-destructively, preview jumps and export retained segments as one video.
- Planned: synchronize camera and audio across cuts and speed changes.
- This phase is not implemented.

## Phase 4 — Export tools

- Implemented: batch queue, destination selection, named presets, common dimensions and framing overlays.
- Planned: validate batch output and preset restoration in game.
- Planned: reduce first-export-menu delay after profiling Flashback's initialization. Any background work must respect the rendering and audio threads.
- Planned: evaluate further export options against Flashback Extras and user feedback.

## Release checks

Before a public release, run a client with Flashback 0.39.10 and verify that the mixins apply. Test audio preview and export, project persistence, split undo/redo, batch destinations, and framing settings. Record the tested Minecraft, Fabric and Flashback versions with the release.
