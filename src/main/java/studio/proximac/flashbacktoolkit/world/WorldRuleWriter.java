package studio.proximac.flashbacktoolkit.world;

import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRules;

final class WorldRuleWriter {
    private WorldRuleWriter() {}

    static GameRules create(FeatureFlagSet features, WorldRuleValues values) {
        GameRules rules = new GameRules(features);
        rules.set(GameRules.RANDOM_TICK_SPEED, values.randomTickSpeed(), null);
        rules.set(GameRules.ADVANCE_TIME, values.advanceTime(), null);
        rules.set(GameRules.ADVANCE_WEATHER, values.advanceWeather(), null);
        rules.set(GameRules.SPAWN_MOBS, values.spawnMobs(), null);
        rules.set(GameRules.MOB_GRIEFING, values.mobGriefing(), null);
        rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, values.fireSpreadRadius(), null);
        rules.set(GameRules.KEEP_INVENTORY, values.keepInventory(), null);
        return rules;
    }
}
