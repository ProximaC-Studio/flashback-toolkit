package studio.proximac.flashbacktoolkit.cuts;

public enum CutMode {
    HARD,
    CROSSFADE,
    SMOOTH_MOVEMENT,
    /** Legacy mode, migrated to CROSSFADE when loaded. */
    VIDEO_ONLY
}
