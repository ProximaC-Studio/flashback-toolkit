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

- Experimental implementation: mark, merge, remove and save non-destructive cut ranges per scene, with timeline indicators and cut undo/redo.
- Experimental implementation: skip cuts during playback and filter export frames into one video using source-time keyframes and a continuous client clock.
- Verify in game: camera, audio, timelapse and freeze behavior at cut boundaries, including saved projects and batch exports.
- Planned: a condensed timeline view and further synchronization improvements as needed.

## Phase 4 — Export tools

- Implemented: batch queue, destination selection, named presets, common dimensions and framing overlays.
- Implemented: shared quick formats and named presets in the native export window.
- Implemented: background FFmpeg loading and incremental client-thread codec cache warmup after replay load.
- Planned: validate batch output and preset restoration in game.
- User reported successful in-game checks of export-menu responsiveness, quick formats, custom preset saving and restoration, batch export and a short vertical export.
- First-export-menu improvement has not been timed in a controlled comparison.
- Planned: evaluate further export options against Flashback Extras and user feedback.

## Remaining phases

### Phase 6 — Recording to world conversion

- Implemented and previously verified: export recorded chunks in the viewed dimension as a separate world at the paused tick.
- Experimental extension: scan the selected dimension across the recording, collect chunk updates and sampled entities, and provide player/NPC markers.
- Implemented: additional world settings and gamerules, safe surface spawn selection and staged chunk validation.
- Verify the full scan, entity markers and world loading in game.

- Investigate converting Flashback recordings into playable Minecraft worlds.
- Assess which world state is actually recorded, including missing chunks, entities and server-side data. Document what can be reconstructed and what cannot.
- Explore an export workflow that preserves the original recording and writes to a separate world directory.

### Phase 7 — Citizens scenes and NPC performance

- Investigate recordings made on Paper servers using Citizens, including how NPCs appear and move in Flashback.
- Profile scenes with many NPCs to identify client rendering, replay playback and editor bottlenecks.
- Evaluate whether Citizens-specific metadata or integration is available and useful. Compare recorded NPCs with player entities before choosing optimizations.
- Explore visibility culling, level of detail or other rendering optimizations where appropriate, while preserving NPC appearance in exports.

### Phase 8 — Lighting controls

- Add a lighting element to the timeline's Add menu if the Flashback integration allows it.
- Explore brightness keyframes that interpolate between values like FOV keyframes. Investigate how to apply the setting during preview and export and restore the user's normal brightness afterward.
- Investigate non-destructive, positionable light sources for cinematic lighting. Explore keyframing position, intensity and falloff, and whether color can be supported.
- Evaluate client-side lighting or visual effects against Minecraft's block-light system. Check chunk updates, shadows, entity lighting and export consistency before choosing an approach.
- Keep virtual lights separate from recorded world data. Assess performance and compatibility with other rendering mods.

### Phase 5 — On-screen editing elements (deferred until last)

- Explore timeline-controlled shapes, text and highlighted blocks rendered directly in the replay editor and export.
- Consider text effects, glows, outlines and highlights, with editable timing and movement.
- Investigate how overlays should attach to screen or world positions and remain consistent between preview and export.

Phase 5 is deferred until the other planned phases are complete. Existing phase numbers are retained for continuity.

## Release checks

Before a public release, run a client with Flashback 0.39.10 and verify that the mixins apply. Test audio preview and export, project persistence, split undo/redo, batch destinations, and framing settings. Record the tested Minecraft, Fabric and Flashback versions with the release.
