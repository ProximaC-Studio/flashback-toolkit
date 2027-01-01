package studio.proximac.flashbacktoolkit.batch;

import com.moulberry.flashback.combo_options.ComboOption;
import net.minecraft.client.resources.language.I18n;

/**
 * Which time range a scene should be exported with, mirroring the fallback
 * tiers Flashback itself uses (in order of specificity): an explicit In/Out
 * range set on the scene, the first/last keyframe on its tracks, or the
 * whole recorded footage.
 */
public enum RangeMode implements ComboOption {

    IN_OUT("flashback_toolkit.range_mode.in_out"),
    KEYFRAMES("flashback_toolkit.range_mode.keyframes"),
    FOOTAGE("flashback_toolkit.range_mode.footage");

    private final String key;

    RangeMode(String key) {
        this.key = key;
    }

    @Override
    public String text() {
        return I18n.get(this.key);
    }
}
