package studio.proximac.flashbacktoolkit.cuts.mixin;

import com.google.gson.JsonArray;
import com.google.gson.annotations.SerializedName;
import com.moulberry.flashback.state.EditorScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import studio.proximac.flashbacktoolkit.cuts.CutData;
import studio.proximac.flashbacktoolkit.cuts.CutRange;
import studio.proximac.flashbacktoolkit.cuts.CutSceneAccess;

import java.util.List;

@Mixin(value = EditorScene.class, remap = false)
public class EditorSceneMixin implements CutSceneAccess {
    // Mixin may discard generic field signatures. A concrete JSON type keeps
    // Flashback's Gson serialization independent of those signatures.
    @Unique
    @SerializedName("flashbackToolkitCuts")
    private JsonArray toolkit$cutData = new JsonArray();

    @Unique private transient List<CutRange> toolkit$cachedCuts;

    @Override public List<CutRange> toolkit$getCuts() {
        if (toolkit$cachedCuts == null) toolkit$cachedCuts = CutData.decode(toolkit$cutData);
        return toolkit$cachedCuts;
    }

    @Override public void toolkit$setCuts(List<CutRange> cuts) {
        toolkit$cachedCuts = List.copyOf(cuts);
        toolkit$cutData = CutData.encode(toolkit$cachedCuts);
    }
}
