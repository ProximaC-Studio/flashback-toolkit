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
        rules.set(GameRules.FIRE_DAMAGE, values.fireDamage(), null);
        rules.set(GameRules.FALL_DAMAGE, values.fallDamage(), null);
        rules.set(GameRules.WATER_SOURCE_CONVERSION, values.waterSourceConversion(), null);
        rules.set(GameRules.TNT_EXPLODES, values.tntExplodes(), null);
        rules.set(GameRules.SPAWN_MONSTERS, values.spawnMonsters(), null);
        rules.set(GameRules.SPAWN_PHANTOMS, values.spawnPhantoms(), null);
        rules.set(GameRules.RAIDS, values.raids(), null);
        rules.set(GameRules.RESPAWN_RADIUS, values.respawnRadius(), null);
        rules.set(GameRules.MAX_SNOW_ACCUMULATION_HEIGHT, values.snowAccumulationHeight(), null);
        return rules;
    }
}
