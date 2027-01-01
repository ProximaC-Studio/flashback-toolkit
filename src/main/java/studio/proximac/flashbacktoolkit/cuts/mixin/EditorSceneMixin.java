package studio.proximac.flashbacktoolkit.cuts.mixin;

import com.google.gson.annotations.SerializedName;
import com.moulberry.flashback.state.EditorScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import studio.proximac.flashbacktoolkit.cuts.CutRange;
import studio.proximac.flashbacktoolkit.cuts.CutSceneAccess;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = EditorScene.class, remap = false)
public class EditorSceneMixin implements CutSceneAccess {
    // Flashback serializes scenes with Gson, including this field in project saves and export snapshots.
    @Unique
    @SerializedName("flashbackToolkitCuts")
    private List<CutRange> toolkit$cuts = new ArrayList<>();

    @Override public List<CutRange> toolkit$getCuts() {
        return toolkit$cuts == null ? List.of() : toolkit$cuts;
    }

    @Override public void toolkit$setCuts(List<CutRange> cuts) {
        toolkit$cuts = new ArrayList<>(cuts);
    }
}
