# Replay cuts

Replay cuts are experimental. They are stored per Flashback scene and leave the original recording and keyframes unchanged.

## Add and adjust a cut

1. Move the playhead to the middle of the section you want to remove.
2. Choose **Add cut at playhead** from the editor menu bar, or use the button in **Replay cuts...**.
3. A short cut appears around the playhead. Drag the handles at either end of the colored strip in the timeline ruler to adjust its start and end.
4. Move the playhead elsewhere and choose **Add cut at playhead** again to create another cut.

Click a cut's strip or its row in **Replay cuts...** to select it. Each compact row shows the source time range when space permits. Hover a row for precise times and duration. Use **X** on a row to restore that range, or use **Undo** and **Redo** for cut edits. Precise bounds remain under **Advanced tick controls** for the selected cut. A cut cannot be dragged across a neighboring cut. Adding at a position already inside a cut selects it.

## Preview and export

Select a cut and choose its mode under **Selected cut mode**.

- **Hard cut** skips the range and jumps directly to the next retained frame.
- **Crossfade** skips the range and dissolves from the last outgoing image into the moving incoming frames.
- **Smooth movement** skips the range and interpolates the camera and matching loaded entities from their outgoing poses toward their incoming poses. It uses smooth acceleration and deceleration.

Set **Transition duration (s)** from 0.1 to 2 seconds for either transition. The default is 0.5 seconds.

Hard cuts use blue timeline strips, crossfades use green strips, and smooth movement uses orange strips. Existing video-only cuts migrate to crossfades. The dissolve can briefly double moving subjects. Smooth movement changes rendered poses only, and can move subjects or the camera through walls. Entities without a matching UUID and type appear at their incoming position. World changes still occur at the cut. Neither transition adds time to the export.

**Skip cuts during playback** makes a playing replay jump over marked ranges and previews transitions. Paused seeking still lets you inspect the original footage. The toggle affects preview only.

Flashback's normal export and Toolkit's batch queue omit the marked ranges and write the remaining frames into one video. The export's existing start/end selection still applies. An entirely removed export range is rejected.

Camera and audio keyframes continue to use original source ticks. Test short exports with audio, speed changes and freeze keyframes before relying on a long render.

## Limitations

The timeline shows original source time. Playback skipping is driven by client ticks, so the preview may briefly show a cut boundary at high playback speeds. Full in-game synchronization still needs verification.

Keep Toolkit installed when saving or exporting a scene that uses cuts. Flashback alone does not apply the cuts and may discard their saved data when resaving.
