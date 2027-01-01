package studio.proximac.flashbacktoolkit.world;

import net.minecraft.world.level.GameType;

/** Settings for the new world. A negative time means use the replay time. */
record WorldOptions(long seed, GameType gameMode, long time, Weather weather, boolean entities, boolean playerMarkers) {
    enum Weather { RECORDED, CLEAR, RAIN, THUNDER }
}
