package studio.proximac.flashbacktoolkit.world;

/** Game rules written into the exported world before it is opened. */
public record WorldRuleValues(int randomTickSpeed, boolean advanceTime, boolean advanceWeather,
                              boolean spawnMobs, boolean mobGriefing, int fireSpreadRadius,
                              boolean keepInventory) {
    public static final WorldRuleValues VANILLA = new WorldRuleValues(3, true, true, true, true, 128, false);
    public static final WorldRuleValues PRESERVE_MAP = new WorldRuleValues(0, false, false, false, false, 0, false);

    public WorldRuleValues {
        randomTickSpeed = Math.clamp(randomTickSpeed, 0, 1000);
        fireSpreadRadius = Math.clamp(fireSpreadRadius, -1, 1000);
    }
}
