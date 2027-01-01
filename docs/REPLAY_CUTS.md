# Replay cuts

Replay cuts are experimental. They are stored per Flashback scene and leave the original recording and keyframes unchanged.

## Add and adjust a cut

1. Move the playhead to the middle of the section you want to remove.
2. Choose **Add cut at playhead** from the editor menu bar, or use the button in **Replay cuts...**.
3. A short cut appears around the playhead. Drag the handles at either end of the colored strip in the timeline ruler to adjust its start and end.
4. Move the playhead elsewhere and choose **Add cut at playhead** again to create another cut.

Click a cut's strip to select it. Open **Replay cuts...** to remove the selected cut, enter precise bounds under **Advanced tick controls**, or undo and redo cut edits. A cut cannot be dragged across a neighboring cut. Adding at a position already inside a cut selects it.

## Preview and export

**Skip cuts during playback** makes a playing replay jump over marked ranges. Paused seeking still lets you inspect the original footage. The toggle affects preview only.

Flashback's normal export and Toolkit's batch queue omit the marked ranges and write the remaining frames into one video. The export's existing start/end selection still applies. An entirely removed export range is rejected.

Camera and audio keyframes continue to use original source ticks. Test short exports with audio, speed changes and freeze keyframes before relying on a long render.

## Limitations

The timeline shows original source time. Playback skipping is driven by client ticks, so the preview may briefly show a cut boundary at high playback speeds. Full in-game synchronization still needs verification.

Keep Toolkit installed when saving or exporting a scene that uses cuts. Flashback alone does not apply the cuts and may discard their saved data when resaving.
