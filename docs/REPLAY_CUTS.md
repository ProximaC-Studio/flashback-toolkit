# Replay cuts

Replay cuts are experimental in 0.2.0-alpha.1. They are stored per Flashback scene and leave the original recording and keyframes unchanged.

## Mark a range

1. Open a replay and select the scene to edit.
2. Open **Replay cuts...** from the editor menu bar.
3. Move the playhead to the first tick to omit and select **Mark cut start**.
4. Move to the first tick to retain after the cut and select **Mark cut end**.
5. Select **Add cut**. You can also enter source ticks directly.

Ranges use the original recording's ticks. The start is included and the end is excluded. Overlapping or touching ranges are merged. The timeline displays marked ranges in red.

Use **Remove** to restore a range, or **Undo cut** and **Redo cut** in the cuts window. These controls maintain their own history for the current editing session.

## Preview and export

**Skip cuts during playback** makes a playing replay jump over marked ranges. Paused seeking still lets you inspect the original footage. The toggle affects preview only.

Flashback's normal export and Toolkit's batch queue omit the marked ranges and write the remaining frames into one video. The export's existing start/end selection still applies. An entirely removed export range is rejected.

Camera and audio keyframes continue to use original source ticks. Export timing is adjusted at cut boundaries. Test short exports with audio, speed changes and freeze keyframes before relying on a long render.

## Limitations

The timeline continues to show source time. This version does not collapse the timeline into a shortened editing ruler. Playback skipping is driven by client ticks, so the preview may briefly show a cut boundary at high playback speeds. Full in-game playback and export synchronization still need verification.

Keep Toolkit installed when saving or exporting a scene that uses cuts. Flashback alone does not apply the cuts and may discard their saved data when resaving.
