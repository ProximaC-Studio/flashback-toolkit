package studio.proximac.flashbacktoolkit.world;

/** Game rules written into the exported world before it is opened. */
public record WorldRuleValues(int randomTickSpeed, boolean advanceTime, boolean advanceWeather,
                              boolean spawnMobs, boolean mobGriefing, int fireSpreadRadius,
                              boolean keepInventory, boolean fireDamage, boolean fallDamage,
                              boolean waterSourceConversion, boolean tntExplodes,
                              boolean spawnMonsters, boolean spawnPhantoms, boolean raids,
                              int respawnRadius, int snowAccumulationHeight) {
    public static final WorldRuleValues VANILLA = new WorldRuleValues(3, true, true, true, true, 128, false,
            true, true, true, true, true, true, true, 10, 1);
    public static final WorldRuleValues PRESERVE_MAP = new WorldRuleValues(0, false, false, false, false, 0, false,
            false, false, false, false, false, false, false, 0, 0);

    public WorldRuleValues {
        randomTickSpeed = Math.clamp(randomTickSpeed, 0, 1000);
        fireSpreadRadius = Math.clamp(fireSpreadRadius, -1, 1000);
        respawnRadius = Math.clamp(respawnRadius, 0, 128);
        snowAccumulationHeight = Math.clamp(snowAccumulationHeight, 0, 8);
    }
}
