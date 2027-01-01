package studio.proximac.flashbacktoolkit.audio.mixin;

import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.change.KeyframeChangePlayAudio;
import com.moulberry.flashback.keyframe.impl.AudioKeyframe;
import com.moulberry.flashback.sound.FlashbackAudioBuffer;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.ImDrawList;
import java.util.TreeMap;
import java.util.function.BiFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.proximac.flashbacktoolkit.audio.AudioClipAccess;
import studio.proximac.flashbacktoolkit.audio.AudioClipSettings;
import studio.proximac.flashbacktoolkit.audio.AudioChangeAccess;
import studio.proximac.flashbacktoolkit.audio.AudioEdgeEditor;

import java.util.function.Consumer;
import java.util.function.UnaryOperator;

@Mixin(value = AudioKeyframe.class, remap = false)
public abstract class AudioKeyframeMixin implements AudioClipAccess {
    @Shadow private FlashbackAudioBuffer audioBuffer;
    @Shadow private void ensureAudioBufferLoaded() { throw new AssertionError(); }
    @Unique private AudioClipSettings toolkit$settings = AudioClipSettings.DEFAULT;

    @Override public AudioClipSettings toolkit$getSettings() { return toolkit$settings; }
    @Override public void toolkit$setSettings(AudioClipSettings settings) { toolkit$settings = settings; }

    @Inject(method = "copy", at = @At("RETURN"))
    private void toolkit$copy(CallbackInfoReturnable<Keyframe> cir) {
        ((AudioClipAccess) cir.getReturnValue()).toolkit$setSettings(toolkit$settings);
    }

    @Inject(method = "createAudioChange", at = @At("HEAD"), cancellable = true)
    private void toolkit$audioChange(int tick, float elapsed, CallbackInfoReturnable<KeyframeChangePlayAudio> cir) {
        ensureAudioBufferLoaded();
        if (audioBuffer == FlashbackAudioBuffer.EMPTY || audioBuffer == null) {
            cir.setReturnValue(null);
            return;
        }
        float duration = audioBuffer.durationInSeconds();
        if (elapsed < 0 || elapsed >= toolkit$settings.duration(duration)) {
            cir.setReturnValue(null);
            return;
        }
        var change = new KeyframeChangePlayAudio(audioBuffer, tick, toolkit$settings.sourceStart() + elapsed);
        ((AudioChangeAccess) change).toolkit$setGain(toolkit$settings.gain(elapsed, duration));
        cir.setReturnValue(change);
    }

    @Inject(method = "getCustomWidthInTicks", at = @At("HEAD"), cancellable = true)
    private void toolkit$width(CallbackInfoReturnable<Float> cir) {
        ensureAudioBufferLoaded();
        if (audioBuffer != null && audioBuffer != FlashbackAudioBuffer.EMPTY) {
            cir.setReturnValue(toolkit$settings.duration(audioBuffer.durationInSeconds()) * 20);
        }
    }

    @Inject(method = "renderEditKeyframe", at = @At("HEAD"))
    private void toolkit$edit(Consumer<Consumer<Keyframe>> update, CallbackInfo ci) {
        if (ImGui.button("Split at playhead")) {
            AudioEdgeEditor.requestSplit((AudioKeyframe) (Object) this);
            ImGui.closeCurrentPopup();
        }
        toolkit$slider("Volume", toolkit$settings.volume(), 0, 2, AudioClipSettings::withVolume, update);
        ensureAudioBufferLoaded();
        if (audioBuffer == null || audioBuffer == FlashbackAudioBuffer.EMPTY
                || audioBuffer.durationInSeconds() <= 0) {
            ImGui.textDisabled("Audio source unavailable");
            return;
        }
        float sourceDuration = audioBuffer.durationInSeconds();
        float clipDuration = toolkit$settings.duration(sourceDuration);
        toolkit$slider("Fade in (s)", toolkit$settings.fadeIn(), 0, Math.max(0.01f, clipDuration),
                AudioClipSettings::withFadeIn, update);
        toolkit$slider("Fade out (s)", toolkit$settings.fadeOut(), 0, Math.max(0.01f, clipDuration),
                AudioClipSettings::withFadeOut, update);
        if (ImGui.collapsingHeader("Advanced")) {
            float end = toolkit$settings.end(sourceDuration);
            toolkit$slider("Source start (s)", toolkit$settings.sourceStart(), 0, end,
                    AudioClipSettings::withStart, update);
            toolkit$slider("Source end (s)", end, Math.min(toolkit$settings.sourceStart(), sourceDuration),
                    sourceDuration, (settings, value) -> settings.withEnd(value >= sourceDuration ? 0 : value), update);
        }
    }

    @Inject(method = "drawOnTimeline", at = @At("HEAD"), cancellable = true)
    private void toolkit$waveform(ImDrawList draw, int size, float x, float y, int colour,
                                  float scale, float minX, float maxX, int tick,
                                  TreeMap<Integer, Keyframe> times, CallbackInfo ci) {
        ensureAudioBufferLoaded();
        if (audioBuffer == null || audioBuffer == FlashbackAudioBuffer.EMPTY || scale <= 0) return;
        float sourceDuration = audioBuffer.durationInSeconds();
        AudioClipSettings settings = AudioEdgeEditor.display(times, tick, toolkit$settings);
        x = AudioEdgeEditor.displayX(times, tick, x, scale);
        float duration = settings.duration(sourceDuration);
        if (sourceDuration <= 0 || duration <= 0) { ci.cancel(); return; }
        float length = duration * 20 / scale;
        var next = times.ceilingEntry(tick + 1);
        if (next != null) {
            float nextX = (next.getKey() - tick) / scale;
            length = Math.min(length, nextX);
        }
        if (length <= 0) { ci.cancel(); return; }
        int fullWidth = Math.clamp((int) (sourceDuration * 20 / scale), 1, 1_000_000);
        byte[] wave = audioBuffer.getAveragedWaveform(fullWidth);
        int start = Math.max(0, (int) (minX - x));
        int end = Math.min((int) length, (int) (maxX - x));
        draw.addRectFilled(x, y - size, x + length, y + size, colour & 0xAAFFFFFF);
        draw.addRect(x, y - size, x + length, y + size, colour);
        for (int i = start; i < end && wave.length > 0; i++) {
            float source = settings.sourceStart() + i * scale / 20;
            int index = Math.clamp((int) (source / sourceDuration * wave.length), 0, wave.length - 1);
            float top = y + size - 2 * size * (wave[index] - (float) Byte.MIN_VALUE) / 255;
            draw.addRectFilled(x + i, top, x + i + 1, y + size, 0xFFE37D77);
        }
        // The envelope is piecewise linear. Include the intersection when fades overlap.
        float visibleDuration = length * scale / 20;
        float[] points = {0, Math.min(visibleDuration, settings.fadeIn()),
                Math.clamp(duration - settings.fadeOut(), 0, visibleDuration),
                Math.clamp(duration * settings.fadeIn() / Math.max(0.0001f, settings.fadeIn() + settings.fadeOut()), 0, visibleDuration),
                visibleDuration};
        java.util.Arrays.sort(points);
        float lastX = x, lastY = 0;
        for (int i = 0; i < points.length; i++) {
            float t = points[i];
            float fadeIn = settings.fadeIn() > 0 ? Math.min(1, t / settings.fadeIn()) : 1;
            float fadeOut = settings.fadeOut() > 0 ? Math.min(1, Math.max(0, (duration - t) / settings.fadeOut())) : 1;
            float gain = settings.volume() * Math.min(fadeIn, fadeOut);
            float px = x + t * 20 / scale;
            float py = y + size - (gain / 2) * size * 2;
            if (i > 0) draw.addLine(lastX, lastY, px, py, 0xFF75DFFF, 1.5f);
            lastX = px;
            lastY = py;
        }
        AudioEdgeEditor.handles(draw, times, tick, x, x + length, y, size, scale, minX, maxX, sourceDuration);
        ci.cancel();
    }

    @Unique
    private void toolkit$slider(String label, float value, float min, float max, BiFunction<AudioClipSettings, Float, AudioClipSettings> edit,
                       Consumer<Consumer<Keyframe>> update) {
        float[] input = {value};
        if (ImGui.sliderFloat(label, input, min, max, "%.2f")) {
            float next = input[0];
            update.accept(keyframe -> {
                AudioClipAccess access = (AudioClipAccess) keyframe;
                access.toolkit$setSettings(edit.apply(access.toolkit$getSettings(), next));
            });
        }
    }
}
