package studio.proximac.flashbacktoolkit.audio.mixin;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.moulberry.flashback.keyframe.impl.AudioKeyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.proximac.flashbacktoolkit.audio.AudioClipAccess;
import studio.proximac.flashbacktoolkit.audio.AudioClipSettings;

import java.lang.reflect.Type;

@Mixin(value = AudioKeyframe.TypeAdapter.class, remap = false)
public class AudioAdapterMixin {
    @Inject(method = "serialize(Lcom/moulberry/flashback/keyframe/impl/AudioKeyframe;Ljava/lang/reflect/Type;Lcom/google/gson/JsonSerializationContext;)Lcom/google/gson/JsonElement;",
            at = @At("RETURN"))
    private void toolkit$write(AudioKeyframe frame, Type type, JsonSerializationContext context,
                               CallbackInfoReturnable<JsonElement> cir) {
        AudioClipSettings s = ((AudioClipAccess) frame).toolkit$getSettings();
        if (s.equals(AudioClipSettings.DEFAULT)) return;
        JsonObject obj = new JsonObject();
        obj.addProperty("volume", s.volume());
        obj.addProperty("start", s.sourceStart());
        obj.addProperty("end", s.sourceEnd());
        obj.addProperty("fadeIn", s.fadeIn());
        obj.addProperty("fadeOut", s.fadeOut());
        cir.getReturnValue().getAsJsonObject().add("toolkit_audio", obj);
    }

    @Inject(method = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lcom/moulberry/flashback/keyframe/impl/AudioKeyframe;",
            at = @At("RETURN"))
    private void toolkit$read(JsonElement json, Type type, JsonDeserializationContext context,
                              CallbackInfoReturnable<AudioKeyframe> cir) {
        try {
            JsonObject obj = json.getAsJsonObject().getAsJsonObject("toolkit_audio");
            if (obj != null) {
                ((AudioClipAccess) cir.getReturnValue()).toolkit$setSettings(new AudioClipSettings(
                        toolkit$value(obj, "volume", 1), toolkit$value(obj, "start", 0), toolkit$value(obj, "end", 0),
                        toolkit$value(obj, "fadeIn", 0), toolkit$value(obj, "fadeOut", 0)));
            }
        } catch (RuntimeException ignored) {
            // Keep the original clip playable if addon data is malformed.
        }
    }

    @Unique
    private static float toolkit$value(JsonObject obj, String key, float fallback) {
        return obj.has(key) ? obj.get(key).getAsFloat() : fallback;
    }
}
